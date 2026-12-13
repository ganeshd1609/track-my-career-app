package com.Interview_Management.Backend.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.Interview_Management.Backend.common.exception.ResourceNotFoundException;
import com.Interview_Management.Backend.company.Company;
import com.Interview_Management.Backend.company.dto.CompanyCreateRequest;
import com.Interview_Management.Backend.coverletter.AiCoverLetterService;
import com.Interview_Management.Backend.coverletter.ChatRole;
import com.Interview_Management.Backend.coverletter.CoverLetterTone;
import com.Interview_Management.Backend.coverletter.dto.ColdEmailChatRequest;
import com.Interview_Management.Backend.coverletter.dto.CoverLetterChatMessage;
import com.Interview_Management.Backend.interview.InterviewRound;
import com.Interview_Management.Backend.interview.InterviewRoundStatus;
import com.Interview_Management.Backend.interview.dto.InterviewRoundRequest;
import com.Interview_Management.Backend.job.dto.JobCreateRequest;
import com.Interview_Management.Backend.job.dto.JobUpdateRequest;
import com.Interview_Management.Backend.note.Note;
import com.Interview_Management.Backend.note.dto.NoteRequest;
import com.Interview_Management.Backend.security.CurrentUser;
import com.Interview_Management.Backend.service.*;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class TenantOwnershipIntegrationTest {
    @Autowired CompanyService companies;
    @Autowired JobService jobs;
    @Autowired NoteService notes;
    @Autowired InterviewRoundService rounds;
    @Autowired CoverLetterChatService letters;
    @Autowired EntityManager db;
    @MockitoBean CurrentUser currentUser;
    @MockitoBean AiCoverLetterService ai;

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    private final CompanyCreateRequest company = new CompanyCreateRequest("Shared name", null, null, null, null, null);
    private final NoteRequest note = new NoteRequest("Private note");
    private final InterviewRoundRequest round = new InterviewRoundRequest("Private round", InterviewRoundStatus.SCHEDULED,
            Instant.parse("2027-01-02T11:00:00Z"), 30, null);

    private record Rows(Integer company, Integer job, UUID note, UUID round) {}

    private JobCreateRequest job(Integer companyId) {
        return new JobCreateRequest("Engineer", null, null, null, null, null, null, companyId,
                null, null, null, null, null, null, null, null, null, List.of(round));
    }

    private Rows createFor(UUID owner) {
        when(currentUser.id()).thenReturn(owner);
        var c = companies.create(company);
        var j = jobs.create(job(c.id()));
        var n = notes.create(j.id(), note);
        db.flush();
        db.clear();
        return new Rows(c.id(), j.id(), n.id(), j.interviewRounds().getFirst().id());
    }

    @Test
    void listsSearchCountsAndCalendarReturnOnlyTheSignedInUsersRows() {
        var foreign = createFor(bob);
        var own = createFor(alice);
        assertThat(companies.list()).extracting(c -> c.id()).containsExactly(own.company());
        var page = jobs.list(0, 1, "Shared name", null, null, null, null, null, null);
        assertThat(page.totalElements()).isOne();
        assertThat(page.content()).extracting(j -> j.id()).containsExactly(own.job());
        assertThat(page.content().getFirst().interviewRounds()).extracting(r -> r.id()).containsExactly(own.round());
        assertThat(jobs.list(0, 1, null, null, foreign.company(), null, null, null, null).totalElements()).isZero();
        assertThat(notes.listAll()).extracting(n -> n.id()).containsExactly(own.note());
        assertThat(rounds.listAll()).extracting(r -> r.id()).containsExactly(own.round());
    }

    @Test
    void foreignIdsCannotBeReadMutatedOrUsedAsParents() {
        var foreign = createFor(bob);
        var own = createFor(alice);
        var move = new JobUpdateRequest("Moved", null, null, null, null, null, foreign.company(), null,
                null, null, null, null, null, null, null, null);
        hidden(() -> companies.get(foreign.company()));
        hidden(() -> companies.update(foreign.company(), company));
        hidden(() -> companies.delete(foreign.company()));
        hidden(() -> jobs.create(job(foreign.company())));
        hidden(() -> jobs.update(own.job(), move));
        hidden(() -> jobs.update(foreign.job(), move));
        hidden(() -> jobs.get(foreign.job()));
        hidden(() -> jobs.changeStatus(foreign.job(), ApplicationStatus.APPLIED));
        hidden(() -> jobs.delete(foreign.job()));
        hidden(() -> notes.listForJob(foreign.job()));
        hidden(() -> notes.create(foreign.job(), note));
        hidden(() -> notes.get(foreign.note()));
        hidden(() -> notes.update(foreign.note(), note));
        hidden(() -> notes.delete(foreign.note()));
        hidden(() -> rounds.list(foreign.job()));
        hidden(() -> rounds.create(foreign.job(), round));
        hidden(() -> rounds.update(own.job(), foreign.round(), round));
        hidden(() -> rounds.delete(own.job(), foreign.round()));
        hidden(() -> rounds.delete(foreign.job(), foreign.round()));
        hidden(() -> letters.generate(new ColdEmailChatRequest(foreign.job(), CoverLetterTone.PROFESSIONAL,
                List.of(new CoverLetterChatMessage(ChatRole.USER, "Draft an email")))));
        verifyNoInteractions(ai);
    }

    @Test
    void legacyRowsWithoutAnOwnerRemainInvisibleIncludingTheirChildren() {
        Company legacy = new Company();
        legacy.setCompanyName("Legacy");
        db.persist(legacy);
        Job legacyJob = new Job();
        legacyJob.setJobTitle("Legacy");
        legacyJob.setCompany(legacy);
        db.persist(legacyJob);
        Note legacyNote = new Note();
        legacyNote.setJob(legacyJob);
        legacyNote.setNote("Legacy");
        db.persist(legacyNote);
        InterviewRound legacyRound = new InterviewRound();
        legacyRound.attachTo(legacyJob);
        legacyRound.setRoundName("Legacy");
        legacyRound.setScheduledAt(round.scheduledAt());
        db.persist(legacyRound);
        db.flush();
        db.clear();
        when(currentUser.id()).thenReturn(alice);
        assertThat(companies.list()).isEmpty();
        assertThat(jobs.list(0, 10, null, null, null, null, null, null, null).content()).isEmpty();
        assertThat(notes.listAll()).isEmpty();
        assertThat(rounds.listAll()).isEmpty();
        hidden(() -> companies.get(legacy.getId()));
        hidden(() -> jobs.get(legacyJob.getId()));
        hidden(() -> notes.get(legacyNote.getId()));
    }

    private void hidden(Runnable action) {
        assertThrows(ResourceNotFoundException.class, action::run);
    }
}
