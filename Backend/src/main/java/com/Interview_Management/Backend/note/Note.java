package com.Interview_Management.Backend.note;

import com.Interview_Management.Backend.common.model.AuditedEntity;
import com.Interview_Management.Backend.job.Job;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "notes", indexes = @Index(name = "idx_notes_job", columnList = "job_id"))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PUBLIC)
public class Note extends AuditedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "BINARY(16)")
    @Setter(AccessLevel.NONE)
    @Getter(AccessLevel.NONE)
    private UUID id;

    public UUID getId() {
        return id;
    }

    @Column(nullable = false, columnDefinition = "TEXT")
    private String note;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false, columnDefinition = "INT")
    private Job job;

    @Transient
    public Integer getJobId() {
        return job == null ? null : job.getId();
    }
}
