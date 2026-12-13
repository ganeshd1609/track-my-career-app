package com.Interview_Management.Backend.job;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface JobRepository extends JpaRepository<Job, Integer>, JpaSpecificationExecutor<Job> {
    Optional<Job> findByIdAndCompany_OwnerId(Integer id, UUID ownerId);

    boolean existsByCompany_IdAndCompany_OwnerId(Integer companyId, UUID ownerId);
}
