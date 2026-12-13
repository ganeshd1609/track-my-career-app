package com.Interview_Management.Backend.interview;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterviewRoundRepository extends JpaRepository<InterviewRound, UUID> {
    List<InterviewRound> findAllByJob_Company_OwnerIdOrderByScheduledAtAsc(UUID ownerId);

    List<InterviewRound> findAllByJob_IdAndJob_Company_OwnerIdOrderByScheduledAtAsc(Integer jobId, UUID ownerId);

    Optional<InterviewRound> findByIdAndJob_IdAndJob_Company_OwnerId(UUID id, Integer jobId, UUID ownerId);
}
