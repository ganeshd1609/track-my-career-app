package com.Interview_Management.Backend.company;

import com.Interview_Management.Backend.common.model.AuditedEntity;
import com.Interview_Management.Backend.job.Job;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "companies", indexes = {
        @Index(name = "idx_companies_name", columnList = "company_name"),
        @Index(name = "idx_companies_owner_name", columnList = "owner_id,company_name")
})
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PUBLIC)
public class Company extends AuditedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    @Getter(AccessLevel.NONE)
    private Integer id;

    @Column(name = "owner_id", updatable = false, columnDefinition = "BINARY(16)")
    private UUID ownerId;

    public Integer getId() {
        return id;
    }

    @Column(name = "company_name", nullable = false, length = 255)
    private String companyName;

    @Transient
    public Integer getCompanyId() {
        return id;
    }

    @Column(columnDefinition = "TEXT")
    private String about;

    @Column(name = "website_url", length = 2048)
    private String websiteUrl;

    @Column(name = "careers_url", length = 2048)
    private String careersUrl;

    @Column(length = 255)
    private String location;

    @Column(length = 255)
    private String industry;

    @OneToMany(mappedBy = "company", fetch = FetchType.LAZY)
    @Setter(AccessLevel.NONE)
    private List<Job> jobs = new ArrayList<>();
}
