package com.fsm.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

/**
 * JPA entity for the existing `jobs` table. Maps only the columns that exist in the schema.
 * Not for API boundaries: controllers and other domains must use JobView (dto), never this class.
 */
@Entity
@Table(name = "jobs")
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", length = 255, nullable = false)
    private String title;

    // Changeset 002 adds `description TEXT NULL`. columnDefinition keeps ddl-auto=validate
    // from expecting VARCHAR(255) for a String field.
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 32, nullable = false)
    private JobStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // Changeset 004 adds `version BIGINT NOT NULL DEFAULT 0`. Optimistic locking for status changes.
    // No setter: only Hibernate changes it.
    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected Job() {
        // required by JPA
    }

    public Job(String title, String description, JobStatus status, Instant createdAt) {
        this.title = title;
        this.description = description;
        this.status = status;
        this.createdAt = createdAt;
    }

    /**
     * Moves the job to {@code next}. Throws IllegalStateException, and leaves the status unchanged,
     * when the transition is not in the spec 2.3 matrix. Callers record the history row.
     */
    public void changeStatus(JobStatus next) {
        if (status == null || !status.canTransitionTo(next)) {
            throw new IllegalStateException("Job status cannot change from " + status + " to " + next);
        }
        this.status = next;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public JobStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
