package com.Interview_Management.Backend.service;

import com.Interview_Management.Backend.common.exception.InvalidRequestException;
import com.Interview_Management.Backend.common.exception.ResourceNotFoundException;
import com.Interview_Management.Backend.coverletter.AiCoverLetterService;
import com.Interview_Management.Backend.coverletter.ChatRole;
import com.Interview_Management.Backend.coverletter.ColdEmailGenerationContext;
import com.Interview_Management.Backend.coverletter.dto.ColdEmailChatRequest;
import com.Interview_Management.Backend.coverletter.dto.ColdEmailDraft;
import com.Interview_Management.Backend.coverletter.dto.CoverLetterChatMessage;
import com.Interview_Management.Backend.job.Job;
import com.Interview_Management.Backend.job.JobRepository;
import com.Interview_Management.Backend.security.CurrentUser;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CoverLetterChatService {
    private static final int MAX_MESSAGES = 15;

    private final JobRepository jobRepository;
    private final AiCoverLetterService aiCoverLetterService;

    private final CurrentUser currentUser;

    public CoverLetterChatService(JobRepository jobRepository, AiCoverLetterService aiCoverLetterService,
                                  CurrentUser currentUser) {
        this.currentUser = currentUser;
        this.jobRepository = jobRepository;
        this.aiCoverLetterService = aiCoverLetterService;
    }

    @Transactional(readOnly = true)
    public ColdEmailDraft generate(ColdEmailChatRequest request) {
        validateConversation(request.messages());
        Job job = jobRepository.findByIdAndCompany_OwnerId(request.jobId(), currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException("Job not found: " + request.jobId()));

        ColdEmailGenerationContext context = new ColdEmailGenerationContext(
                job.getJobTitle(), job.getCompany().getCompanyName(), job.getJobDescription(),
                request.tone(), List.copyOf(request.messages()));
        return aiCoverLetterService.generate(context);
    }

    private void validateConversation(List<CoverLetterChatMessage> messages) {
        if (messages == null || messages.isEmpty() || messages.size() > MAX_MESSAGES) {
            throw new InvalidRequestException("A chat request must include 1 to 15 messages.");
        }
        for (int index = 0; index < messages.size(); index++) {
            ChatRole expectedRole = index % 2 == 0 ? ChatRole.USER : ChatRole.ASSISTANT;
            if (messages.get(index) == null || messages.get(index).role() != expectedRole) {
                throw new InvalidRequestException("Chat messages must alternate between user and assistant.");
            }
        }
        if (messages.get(messages.size() - 1).role() != ChatRole.USER) {
            throw new InvalidRequestException("The latest chat message must be from the user.");
        }
    }
}
