package com.fsm.api.common;

/**
 * Thrown when a job was changed by another request between read and write (optimistic lock conflict).
 * The caller should reload the job and try again.
 */
public class JobConcurrentModificationException extends RuntimeException {

    private final Long jobId;

    public JobConcurrentModificationException(Long jobId, Throwable cause) {
        super("Job " + jobId + " was changed by another request. Reload it and try again.", cause);
        this.jobId = jobId;
    }

    public Long getJobId() {
        return jobId;
    }
}
