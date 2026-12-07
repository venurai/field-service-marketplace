package com.fsm.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

/**
 * Append-only row of the `job_status_history` table. Written once, never updated or deleted.
 * Every column is updatable = false and there are no setters. job_id is a plain Long on purpose:
 * the history is read through JobService, not through a mapped association on Job.
 */
@Entity
@Table(name = "job_status_history")
public class JobStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "job_id", nullable = false, updatable = false)
    private Long jobId;

    @Enumerated(EnumType.STRING)
    @Column(name = "old_status", length = 32, nullable = true, updatable = false)
    private JobStatus oldStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", length = 32, nullable = false, updatable = false)
    private JobStatus newStatus;

    @Column(name = "actor_user_id", nullable = true, updatable = false)
    private Long actorUserId;

    @Column(name = "reason", length = 255, nullable = true, updatable = false)
    private String reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected JobStatusHistory() {
        // required by JPA
    }

    /**
     * @param oldStatus null only for the creation row (no previous state)
     * @param actorUserId null when the change has no user actor
     * @param reason null when no reason was given
     */
    public JobStatusHistory(Long jobId, JobStatus oldStatus, JobStatus newStatus,
                            Long actorUserId, String reason, Instant createdAt) {
        this.jobId = Objects.requireNonNull(jobId, "jobId");
        this.oldStatus = oldStatus;
        this.newStatus = Objects.requireNonNull(newStatus, "newStatus");
        this.actorUserId = actorUserId;
        this.reason = reason;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public Long getId() {
        return id;
    }

    public Long getJobId() {
        return jobId;
    }

    public JobStatus getOldStatus() {
        return oldStatus;
    }

    public JobStatus getNewStatus() {
        return newStatus;
    }

    public Long getActorUserId() {
        return actorUserId;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
