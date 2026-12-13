package com.Interview_Management.Backend.company;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Integer> {
    List<Company> findAllByOwnerIdOrderByCompanyNameAsc(UUID ownerId);

    Optional<Company> findByIdAndOwnerId(Integer id, UUID ownerId);
}
