package com.fsm.api.service;

import com.fsm.api.dto.CreateJobCommand;
import com.fsm.api.dto.JobView;

import java.util.List;
import java.util.Optional;

/** Public service interface for jobs. Other domains depend on this, never on JobRepository. */
public interface JobService {

    /** Creates a job in the DRAFT state. Throws IllegalArgumentException when the title is missing or too long. */
    JobView create(CreateJobCommand command);

    /** Returns the job, or empty when no job has this id. Throws IllegalArgumentException when id is null. */
    Optional<JobView> findById(Long id);

    /** Returns all jobs ordered by id ascending. No pagination yet. */
    List<JobView> list();
}
