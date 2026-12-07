package com.fsm.api.entity;

import java.util.EnumSet;

/**
 * Job lifecycle states. Names and order must match the ck_jobs_status CHECK constraint
 * in database/changelog/changes/001-create-jobs-table.sql (enforced by JobStatusTest).
 *
 * The transition matrix below is spec section 2.3. Nothing transitions into DRAFT except creation.
 */
public enum JobStatus {
    DRAFT,
    OPEN,
    IN_REVIEW,
    ASSIGNED,
    IN_PROGRESS,
    COMPLETION_PENDING,
    COMPLETED,
    CANCELLED,
    EXPIRED,
    DISPUTED;

    /** True only for the 18 edges in spec 2.3. Self-transitions and null targets are rejected. */
    public boolean canTransitionTo(JobStatus next) {
        return next != null && allowedNext().contains(next);
    }

    private EnumSet<JobStatus> allowedNext() {
        return switch (this) {
            case DRAFT -> EnumSet.of(OPEN, CANCELLED);
            case OPEN -> EnumSet.of(IN_REVIEW, ASSIGNED, CANCELLED, EXPIRED);
            case IN_REVIEW -> EnumSet.of(OPEN, ASSIGNED, CANCELLED);
            case ASSIGNED -> EnumSet.of(IN_PROGRESS, CANCELLED, DISPUTED);
            case IN_PROGRESS -> EnumSet.of(COMPLETION_PENDING, CANCELLED, DISPUTED);
            case COMPLETION_PENDING -> EnumSet.of(COMPLETED, IN_PROGRESS, DISPUTED);
            case COMPLETED, CANCELLED, EXPIRED, DISPUTED -> EnumSet.noneOf(JobStatus.class);
        };
    }
}
