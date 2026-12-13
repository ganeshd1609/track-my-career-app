package com.Interview_Management.Backend.job;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class JobSpecifications {
    private JobSpecifications() {
    }

    public static Specification<Job> ownedBy(UUID ownerId) {
        return (root, query, cb) -> cb.equal(root.get("company").get("ownerId"), ownerId);
    }

    public static Specification<Job> search(String search) {
        if (search == null || search.isBlank()) return Specification.<Job>unrestricted();
        String pattern = "%" + search.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("jobTitle")), pattern),
                cb.like(cb.lower(root.join("company").get("companyName")), pattern));
    }

    public static Specification<Job> status(ApplicationStatus status) {
        return status == null ? Specification.<Job>unrestricted()
                : (root, query, cb) -> cb.equal(root.get("appliedStatus"), status);
    }

    public static Specification<Job> company(Integer companyId) {
        return companyId == null ? Specification.<Job>unrestricted()
                : (root, query, cb) -> cb.equal(root.get("company").get("id"), companyId);
    }

    public static Specification<Job> deadlineFrom(LocalDate date) {
        return date == null ? Specification.<Job>unrestricted()
                : (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("deadline"), date);
    }

    public static Specification<Job> deadlineTo(LocalDate date) {
        return date == null ? Specification.<Job>unrestricted()
                : (root, query, cb) -> cb.lessThanOrEqualTo(root.get("deadline"), date);
    }
}
