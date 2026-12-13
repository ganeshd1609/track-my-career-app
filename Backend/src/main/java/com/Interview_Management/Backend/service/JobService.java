package com.Interview_Management.Backend.service;

import com.Interview_Management.Backend.activity.ActivityType;
import com.Interview_Management.Backend.activity.ApplicationActivity;
import com.Interview_Management.Backend.activity.ApplicationActivityRepository;
import com.Interview_Management.Backend.common.exception.InvalidRequestException;
import com.Interview_Management.Backend.common.exception.ResourceNotFoundException;
import com.Interview_Management.Backend.company.Company;
import com.Interview_Management.Backend.company.CompanyRepository;
import com.Interview_Management.Backend.job.ApplicationStatus;
import com.Interview_Management.Backend.job.Job;
import com.Interview_Management.Backend.job.JobPriority;
import com.Interview_Management.Backend.job.JobRepository;
import com.Interview_Management.Backend.job.JobSpecifications;
import com.Interview_Management.Backend.job.JobType;
import com.Interview_Management.Backend.job.WorkMode;
import com.Interview_Management.Backend.interview.InterviewRound;
import com.Interview_Management.Backend.interview.dto.InterviewRoundResponse;
import com.Interview_Management.Backend.job.dto.JobCreateRequest;
import com.Interview_Management.Backend.job.dto.JobResponse;
import com.Interview_Management.Backend.job.dto.JobUpdateRequest;
import com.Interview_Management.Backend.job.dto.PagedResponse;
import com.Interview_Management.Backend.security.CurrentUser;
import java.time.LocalDate;
import java.util.Set;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobService {
    private static final int MAX_PAGE_SIZE = 50;
    private static final Set<String> SORT_FIELDS = Set.of(
            "createdAt", "appliedDate", "deadline", "jobTitle", "appliedStatus");

    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final ApplicationActivityRepository activityRepository;
    private final CurrentUser currentUser;

    public JobService(JobRepository jobRepository, CompanyRepository companyRepository,
                      ApplicationActivityRepository activityRepository, CurrentUser currentUser) {
        this.currentUser = currentUser;
        this.jobRepository = jobRepository;
        this.companyRepository = companyRepository;
        this.activityRepository = activityRepository;
    }

    @Transactional
    public JobResponse create(JobCreateRequest request) {
        Company company = companyRepository.findByIdAndOwnerId(request.companyId(), currentUser.id())
                .orElseThrow(() -> missingCompany(request.companyId()));
        Job job = new Job();
        applyCreateFields(job, request);
        job.setCompany(company);
        if (request.interviewRounds() != null) {
            request.interviewRounds().forEach(roundRequest -> {
                InterviewRound round = new InterviewRound();
                round.setRoundName(roundRequest.roundName());
                round.setStatus(roundRequest.status());
                round.setScheduledAt(roundRequest.scheduledAt());
                round.setDurationMinutes(roundRequest.durationMinutes());
                round.setMeetingUrl(roundRequest.meetingUrl());
                job.addInterviewRound(round);
            });
        }
        if (job.getAppliedStatus() == null) job.setAppliedStatus(ApplicationStatus.PLANNED);
        if (job.getAppliedStatus() == ApplicationStatus.APPLIED && job.getAppliedDate() == null) {
            job.setAppliedDate(LocalDate.now());
        }
        Job saved = jobRepository.save(job);
        recordActivity(saved, ActivityType.JOB_CREATED, "Job created", null);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<JobResponse> list(int page, int size, String search, ApplicationStatus status,
                                           Integer companyId, LocalDate deadlineFrom, LocalDate deadlineTo,
                                           String sortBy, String sortDirection) {
        if (page < 0) throw new InvalidRequestException("page must be zero or greater");
        if (size < 1 || size > MAX_PAGE_SIZE) throw new InvalidRequestException("size must be between 1 and 50");
        if (deadlineFrom != null && deadlineTo != null && deadlineFrom.isAfter(deadlineTo)) {
            throw new InvalidRequestException("deadlineFrom must be on or before deadlineTo");
        }
        String field = sortBy == null || sortBy.isBlank() ? "createdAt" : sortBy;
        if (!SORT_FIELDS.contains(field)) throw new InvalidRequestException("Unsupported sortBy field: " + field);
        String direction = sortDirection == null || sortDirection.isBlank() ? "desc" : sortDirection;
        Sort.Direction sortOrder;
        try {
            sortOrder = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException exception) {
            throw new InvalidRequestException("sortDirection must be asc or desc");
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortOrder, field));
        Specification<Job> specification = JobSpecifications.ownedBy(currentUser.id())
                .and(JobSpecifications.search(search))
                .and(JobSpecifications.status(status))
                .and(JobSpecifications.company(companyId))
                .and(JobSpecifications.deadlineFrom(deadlineFrom))
                .and(JobSpecifications.deadlineTo(deadlineTo));
        Page<JobResponse> result = jobRepository.findAll(specification, pageable).map(this::toResponse);
        return new PagedResponse<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public JobResponse get(Integer id) {
        return toResponse(findJob(id));
    }

    @Transactional
    public JobResponse update(Integer id, JobUpdateRequest request) {
        Job job = findJob(id);
        if (request.appliedDate() != null && job.getAppliedDate() == null) {
            throw new InvalidRequestException("appliedDate can be set only after the job is applied");
        }
        Company company = companyRepository.findByIdAndOwnerId(request.companyId(), currentUser.id())
                .orElseThrow(() -> missingCompany(request.companyId()));
        job.setJobTitle(request.jobTitle());
        job.setJobDescription(request.jobDescription());
        job.setAppliedDate(request.appliedDate());
        job.setDeadline(request.deadline());
        job.setJobUrl(request.jobUrl());
        job.setApplicationUrl(request.applicationUrl());
        job.setCompany(company);
        job.setLocation(request.location());
        job.setWorkMode(request.workMode() == null ? WorkMode.NOT_SPECIFIED : request.workMode());
        job.setJobType(request.jobType() == null ? JobType.OTHER : request.jobType());
        job.setRequiredSkills(request.requiredSkills());
        job.setEligibilityCriteria(request.eligibilityCriteria());
        job.setSalaryMin(request.salaryMin());
        job.setSalaryMax(request.salaryMax());
        job.setSource(request.source());
        job.setPriority(request.priority() == null ? JobPriority.MEDIUM : request.priority());
        return toResponse(jobRepository.save(job));
    }

    @Transactional
    public JobResponse changeStatus(Integer id, ApplicationStatus newStatus) {
        Job job = findJob(id);
        ApplicationStatus previous = job.getAppliedStatus();
        if (previous != newStatus) {
            job.setAppliedStatus(newStatus);
            if (newStatus == ApplicationStatus.APPLIED && job.getAppliedDate() == null) {
                job.setAppliedDate(LocalDate.now());
            }
            jobRepository.save(job);
            recordActivity(job, ActivityType.STATUS_CHANGED,
                    "Application status changed", previous + " -> " + newStatus);
        }
        return toResponse(job);
    }

    @Transactional
    public void delete(Integer id) {
        Job job = findJob(id);
        jobRepository.delete(job);
    }

    private Job findJob(Integer id) {
        return jobRepository.findByIdAndCompany_OwnerId(id, currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException("Job not found: " + id));
    }

    private ResourceNotFoundException missingCompany(Integer id) {
        return new ResourceNotFoundException("Company ID " + id
                + " does not exist. Use an existing companyId or create the company first.");
    }

    private void recordActivity(Job job, ActivityType type, String title, String description) {
        ApplicationActivity activity = new ApplicationActivity();
        activity.setJob(job);
        activity.setActivityType(type);
        activity.setTitle(title);
        activity.setDescription(description);
        activityRepository.save(activity);
    }

    private void applyCreateFields(Job job, JobCreateRequest request) {
        job.setJobTitle(request.jobTitle());
        job.setJobDescription(request.jobDescription());
        job.setAppliedStatus(request.appliedStatus() == null ? ApplicationStatus.PLANNED : request.appliedStatus());
        job.setAppliedDate(request.appliedDate());
        job.setDeadline(request.deadline());
        job.setJobUrl(request.jobUrl());
        job.setApplicationUrl(request.applicationUrl());
        job.setLocation(request.location());
        job.setWorkMode(request.workMode() == null ? WorkMode.NOT_SPECIFIED : request.workMode());
        job.setJobType(request.jobType() == null ? JobType.OTHER : request.jobType());
        job.setRequiredSkills(request.requiredSkills());
        job.setEligibilityCriteria(request.eligibilityCriteria());
        job.setSalaryMin(request.salaryMin());
        job.setSalaryMax(request.salaryMax());
        job.setSource(request.source());
        job.setPriority(request.priority() == null ? JobPriority.MEDIUM : request.priority());
    }

    private JobResponse toResponse(Job job) {
        List<InterviewRoundResponse> interviewRounds = job.getInterviewRounds().stream()
                .sorted(Comparator.comparing(InterviewRound::getScheduledAt))
                .map(round -> new InterviewRoundResponse(round.getId(), job.getId(), round.getRoundName(),
                        round.getStatus(), round.getScheduledAt(), round.getDurationMinutes(), round.getMeetingUrl(),
                        job.getJobTitle(), job.getCompany().getCompanyName()))
                .toList();
        return new JobResponse(job.getId(), job.getJobTitle(), job.getJobDescription(), job.getAppliedStatus(),
                job.getAppliedDate(), job.getDeadline(), job.getJobUrl(), job.getApplicationUrl(),
                job.getCompany().getId(), job.getCompany().getCompanyName(), job.getLocation(),
                job.getWorkMode(), job.getJobType(), job.getRequiredSkills(), job.getEligibilityCriteria(),
                job.getSalaryMin(), job.getSalaryMax(), job.getSource(), job.getPriority(),
                job.getCreatedAt(), job.getUpdatedAt(), interviewRounds);
    }
}
