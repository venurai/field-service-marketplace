package com.fsm.api.service;

import com.fsm.api.entity.JobStatus;

/** Thrown when a job status change is not in the spec 2.3 transition matrix. No write happens. */
public class InvalidJobTransitionException extends RuntimeException {

    private final JobStatus from;
    private final JobStatus to;

    public InvalidJobTransitionException(JobStatus from, JobStatus to) {
        super("Job status cannot change from " + from + " to " + to + ".");
        this.from = from;
        this.to = to;
    }

    public JobStatus getFrom() {
        return from;
    }

    public JobStatus getTo() {
        return to;
    }
}
