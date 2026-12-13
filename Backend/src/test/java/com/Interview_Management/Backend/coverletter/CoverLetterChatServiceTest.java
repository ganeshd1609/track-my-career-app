package com.Interview_Management.Backend.coverletter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.Interview_Management.Backend.common.exception.InvalidRequestException;
import com.Interview_Management.Backend.company.Company;
import com.Interview_Management.Backend.coverletter.dto.ColdEmailChatRequest;
import com.Interview_Management.Backend.coverletter.dto.ColdEmailDraft;
import com.Interview_Management.Backend.coverletter.dto.CoverLetterChatMessage;
import com.Interview_Management.Backend.job.Job;
import com.Interview_Management.Backend.job.JobRepository;
import com.Interview_Management.Backend.service.CoverLetterChatService;
import com.Interview_Management.Backend.security.CurrentUser;
import java.util.UUID;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CoverLetterChatServiceTest {
    @Mock
    private JobRepository jobRepository;
    @Mock
    private AiCoverLetterService aiCoverLetterService;
    @Mock
    private Job job;
    @Mock
    private Company company;

    private CoverLetterChatService service;
    @Mock private CurrentUser currentUser;

    @BeforeEach
    void setUp() {
        service = new CoverLetterChatService(jobRepository, aiCoverLetterService, currentUser);
    }

    @Test
    void generateUsesSelectedJobAndUserConversation() {
        UUID owner = UUID.randomUUID();
        when(currentUser.id()).thenReturn(owner);
        when(jobRepository.findByIdAndCompany_OwnerId(8, owner)).thenReturn(Optional.of(job));
        when(job.getJobTitle()).thenReturn("Software Engineer");
        when(job.getCompany()).thenReturn(company);
        when(job.getJobDescription()).thenReturn("Build reliable services.");
        when(company.getCompanyName()).thenReturn("Example Company");
        ColdEmailDraft expected = new ColdEmailDraft("Engineer role", "Hello, I am interested in the role.");
        when(aiCoverLetterService.generate(any())).thenReturn(expected);
        ColdEmailChatRequest request = new ColdEmailChatRequest(8, CoverLetterTone.PROFESSIONAL,
                List.of(new CoverLetterChatMessage(ChatRole.USER, "Mention my Java project.")));

        ColdEmailDraft result = service.generate(request);

        assertEquals(expected, result);
        var context = org.mockito.ArgumentCaptor.forClass(ColdEmailGenerationContext.class);
        verify(aiCoverLetterService).generate(context.capture());
        assertEquals("Software Engineer", context.getValue().jobTitle());
        assertEquals("Example Company", context.getValue().companyName());
        assertEquals("Mention my Java project.", context.getValue().messages().getFirst().content());
    }

    @Test
    void generateRejectsConversationEndingWithAssistant() {
        ColdEmailChatRequest request = new ColdEmailChatRequest(8, CoverLetterTone.PROFESSIONAL,
                List.of(new CoverLetterChatMessage(ChatRole.ASSISTANT, "Untrusted draft")));

        assertThrows(InvalidRequestException.class, () -> service.generate(request));
    }
}
