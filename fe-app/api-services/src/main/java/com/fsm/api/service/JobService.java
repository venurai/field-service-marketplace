package com.fsm.api.service;

import com.fsm.api.dto.CreateJobCommand;
import com.fsm.api.dto.JobView;
import com.fsm.api.dto.TransitionJobCommand;

import java.util.List;
import java.util.Optional;

/** Public service interface for jobs. Other domains depend on this, never on JobRepository. */
public interface JobService {

    /**
     * Creates a job in the DRAFT state and records the creation in the status history.
     * Throws ValidationFailedException when the title is missing or too long.
     */
    JobView create(CreateJobCommand command);

    /** Returns the job, or empty when no job has this id. Throws IllegalArgumentException when id is null. */
    Optional<JobView> findById(Long id);

    /** Returns all jobs ordered by id ascending. No pagination yet. */
    List<JobView> list();

    /**
     * Changes the job status after checking the spec 2.3 matrix, and records the change in the history.
     * Throws JobNotFoundException, InvalidJobTransitionException, ValidationFailedException (reason too long)
     * or JobConcurrentModificationException (another request changed the job first).
     * Authorization of the actor is not checked here (M7).
     */
    JobView transition(TransitionJobCommand command);
}
