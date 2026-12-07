package com.fsm.api.service;

/** Thrown when no job has the requested id. */
public class JobNotFoundException extends RuntimeException {

    private final Long jobId;

    public JobNotFoundException(Long jobId) {
        super("Job " + jobId + " was not found.");
        this.jobId = jobId;
    }

    public Long getJobId() {
        return jobId;
    }
}
