package com.fsm.api.entity;

/**
 * Job lifecycle states. Names and order must match the ck_jobs_status CHECK constraint
 * in database/changelog/changes/001-create-jobs-table.sql (enforced by JobStatusTest).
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
    DISPUTED
}
