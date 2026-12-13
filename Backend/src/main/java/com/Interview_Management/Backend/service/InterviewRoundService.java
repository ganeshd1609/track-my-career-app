package com.Interview_Management.Backend.service;

import com.Interview_Management.Backend.common.exception.ResourceNotFoundException;
import com.Interview_Management.Backend.interview.InterviewRound;
import com.Interview_Management.Backend.interview.InterviewRoundRepository;
import com.Interview_Management.Backend.interview.dto.InterviewRoundRequest;
import com.Interview_Management.Backend.interview.dto.InterviewRoundResponse;
import com.Interview_Management.Backend.job.Job;
import com.Interview_Management.Backend.job.JobRepository;
import java.util.List;
import java.util.UUID;
import com.Interview_Management.Backend.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InterviewRoundService {
    private final InterviewRoundRepository interviewRoundRepository;
    private final JobRepository jobRepository;

    private final CurrentUser currentUser;

    public InterviewRoundService(InterviewRoundRepository interviewRoundRepository, JobRepository jobRepository,
                                 CurrentUser currentUser) {
        this.currentUser = currentUser;
        this.interviewRoundRepository = interviewRoundRepository;
        this.jobRepository = jobRepository;
    }

    @Transactional(readOnly = true)
    public List<InterviewRoundResponse> list(Integer jobId) {
        requireJob(jobId);
        return interviewRoundRepository.findAllByJob_IdAndJob_Company_OwnerIdOrderByScheduledAtAsc(jobId, currentUser.id()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InterviewRoundResponse> listAll() {
        return interviewRoundRepository.findAllByJob_Company_OwnerIdOrderByScheduledAtAsc(currentUser.id()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public InterviewRoundResponse create(Integer jobId, InterviewRoundRequest request) {
        Job job = requireJob(jobId);
        InterviewRound round = new InterviewRound();
        apply(round, request);
        round.attachTo(job);
        return toResponse(interviewRoundRepository.save(round));
    }

    @Transactional
    public InterviewRoundResponse update(Integer jobId, UUID interviewId, InterviewRoundRequest request) {
        InterviewRound round = findRound(jobId, interviewId);
        apply(round, request);
        return toResponse(interviewRoundRepository.save(round));
    }

    @Transactional
    public void delete(Integer jobId, UUID interviewId) {
        interviewRoundRepository.delete(findRound(jobId, interviewId));
    }

    private Job requireJob(Integer jobId) {
        return jobRepository.findByIdAndCompany_OwnerId(jobId, currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException("Job not found: " + jobId));
    }

    private InterviewRound findRound(Integer jobId, UUID interviewId) {
        requireJob(jobId);
        return interviewRoundRepository.findByIdAndJob_IdAndJob_Company_OwnerId(interviewId, jobId, currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Interview round " + interviewId + " not found for job " + jobId));
    }

    private void apply(InterviewRound round, InterviewRoundRequest request) {
        round.setRoundName(request.roundName());
        round.setStatus(request.status());
        round.setScheduledAt(request.scheduledAt());
        round.setDurationMinutes(request.durationMinutes());
        round.setMeetingUrl(request.meetingUrl());
    }

    private InterviewRoundResponse toResponse(InterviewRound round) {
        return new InterviewRoundResponse(round.getId(), round.getJob().getId(), round.getRoundName(),
                round.getStatus(), round.getScheduledAt(), round.getDurationMinutes(), round.getMeetingUrl(),
                round.getJob().getJobTitle(), round.getJob().getCompany().getCompanyName());
    }
}
