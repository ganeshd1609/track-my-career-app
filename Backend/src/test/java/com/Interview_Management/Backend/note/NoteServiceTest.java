package com.Interview_Management.Backend.note;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.Interview_Management.Backend.common.exception.ResourceNotFoundException;
import com.Interview_Management.Backend.company.Company;
import com.Interview_Management.Backend.job.Job;
import com.Interview_Management.Backend.job.JobRepository;
import com.Interview_Management.Backend.note.dto.NoteRequest;
import com.Interview_Management.Backend.service.NoteService;
import com.Interview_Management.Backend.security.CurrentUser;
import java.util.UUID;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NoteServiceTest {
    @Mock
    private NoteRepository noteRepository;
    @Mock
    private JobRepository jobRepository;
    @Mock
    private Job job;
    @Mock
    private Company company;

    private NoteService service;
    @Mock private CurrentUser currentUser;
    private final UUID owner = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(currentUser.id()).thenReturn(owner);
        service = new NoteService(noteRepository, jobRepository, currentUser);
    }

    @Test
    void createTrimsNoteAndIncludesJobAndCompanyContext() {
        when(jobRepository.findByIdAndCompany_OwnerId(12, owner)).thenReturn(Optional.of(job));
        when(job.getId()).thenReturn(12);
        when(job.getJobTitle()).thenReturn("Backend Engineer");
        when(job.getCompany()).thenReturn(company);
        when(company.getId()).thenReturn(4);
        when(company.getCompanyName()).thenReturn("Example Company");
        when(noteRepository.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.create(12, new NoteRequest("  Follow up with the recruiter  "));

        assertEquals(12, response.jobId());
        assertEquals("Backend Engineer", response.jobTitle());
        assertEquals(4, response.companyId());
        assertEquals("Example Company", response.companyName());
        assertEquals("Follow up with the recruiter", response.note());
        verify(noteRepository).save(any(Note.class));
    }

    @Test
    void createRejectsUnknownJob() {
        when(jobRepository.findByIdAndCompany_OwnerId(12, owner)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.create(12, new NoteRequest("Remember to follow up")));
    }
}
