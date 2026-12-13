package com.Interview_Management.Backend.note;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.Interview_Management.Backend.company.Company;
import com.Interview_Management.Backend.company.CompanyRepository;
import com.Interview_Management.Backend.job.Job;
import com.Interview_Management.Backend.job.JobRepository;
import com.Interview_Management.Backend.note.dto.NoteRequest;
import com.Interview_Management.Backend.service.NoteService;
import com.Interview_Management.Backend.security.CurrentUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.mockito.Mockito.when;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class NotePersistenceIntegrationTest {
    @MockitoBean private CurrentUser currentUser;
    @Autowired
    private NoteService noteService;
    @Autowired
    private NoteRepository noteRepository;
    @Autowired
    private JobRepository jobRepository;
    @Autowired
    private CompanyRepository companyRepository;

    @Test
    void notesPersistWithCompanyContextAndSupportUpdateAndDelete() {
        Company company = new Company();
        UUID owner = UUID.randomUUID();
        when(currentUser.id()).thenReturn(owner);
        company.setOwnerId(owner);
        company.setCompanyName("Note Integration " + UUID.randomUUID());
        Company savedCompany = companyRepository.saveAndFlush(company);

        Job job = new Job();
        job.setJobTitle("Backend Engineer");
        job.setCompany(savedCompany);
        Job savedJob = jobRepository.saveAndFlush(job);

        var created = noteService.create(savedJob.getId(), new NoteRequest("Research company products"));

        assertNotNull(created.id());
        assertEquals(savedJob.getId(), created.jobId());
        assertEquals(savedCompany.getId(), created.companyId());
        assertEquals(savedCompany.getCompanyName(), created.companyName());
        assertEquals(1, noteService.listForJob(savedJob.getId()).size());
        assertTrue(noteService.listAll().stream().anyMatch(note -> created.id().equals(note.id())));

        var updated = noteService.update(created.id(), new NoteRequest("Prepare recruiter questions"));
        assertEquals("Prepare recruiter questions", updated.note());

        noteService.delete(created.id());
        noteRepository.flush();
        assertFalse(noteRepository.existsById(created.id()));
    }
}
