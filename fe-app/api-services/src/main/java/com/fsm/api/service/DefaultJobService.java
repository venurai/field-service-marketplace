package com.fsm.api.service;

import com.fsm.api.common.JobConcurrentModificationException;
import com.fsm.api.common.ProblemResponse.FieldViolation;
import com.fsm.api.common.ValidationFailedException;
import com.fsm.api.dto.CreateJobCommand;
import com.fsm.api.dto.JobView;
import com.fsm.api.dto.TransitionJobCommand;
import com.fsm.api.entity.Job;
import com.fsm.api.entity.JobStatus;
import com.fsm.api.entity.JobStatusHistory;
import com.fsm.api.repository.JobRepository;
import com.fsm.api.repository.JobStatusHistoryRepository;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
class DefaultJobService implements JobService {

    static final int TITLE_MAX_LENGTH = 255;
    static final int REASON_MAX_LENGTH = 255;

    private final JobRepository jobs;
    private final JobStatusHistoryRepository history;
    private final Clock clock;

    DefaultJobService(JobRepository jobs, JobStatusHistoryRepository history, Clock clock) {
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.history = Objects.requireNonNull(history, "history");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    @Transactional
    public JobView create(CreateJobCommand command) {
        Objects.requireNonNull(command, "command");
        String title = command.title();
        List<FieldViolation> errors = new ArrayList<>();
        if (title == null || title.isBlank()) {
            errors.add(new FieldViolation("title", "title is required"));
        } else if (title.length() > TITLE_MAX_LENGTH) {
            errors.add(new FieldViolation("title", "title must be at most " + TITLE_MAX_LENGTH + " characters"));
        }
        if (!errors.isEmpty()) {
            throw new ValidationFailedException(errors);
        }

        // One clock reading for both the job and its creation history row.
        Instant now = clock.instant();
        Job saved = jobs.save(new Job(title, command.description(), JobStatus.DRAFT, now));
        history.saveAndFlush(new JobStatusHistory(
                saved.getId(), null, JobStatus.DRAFT, command.actorUserId(), null, now));
        return toView(saved);
    }

    @Override
    @Transactional
    public JobView transition(TransitionJobCommand command) {
        Objects.requireNonNull(command, "command");
        Long jobId = Objects.requireNonNull(command.jobId(), "jobId");
        JobStatus target = Objects.requireNonNull(command.target(), "target");
        String reason = command.reason();
        validateReason(reason);

        Job job = jobs.findById(jobId).orElseThrow(() -> new JobNotFoundException(jobId));
        JobStatus from = job.getStatus();
        if (!from.canTransitionTo(target)) {
            throw new InvalidJobTransitionException(from, target);
        }

        job.changeStatus(target);
        try {
            jobs.saveAndFlush(job);
        } catch (OptimisticLockingFailureException conflict) {
            throw new JobConcurrentModificationException(jobId, conflict);
        }

        // Written only after the job update succeeded. Same transaction, so both commit or neither does.
        history.saveAndFlush(new JobStatusHistory(
                jobId, from, target, command.actorUserId(), reason, clock.instant()));
        return toView(job);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<JobView> findById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("id is required");
        }
        return jobs.findById(id).map(DefaultJobService::toView);
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobView> list() {
        return jobs.findAllByOrderByIdAsc().stream()
                .map(DefaultJobService::toView)
                .toList();
    }

    private static void validateReason(String reason) {
        if (reason != null && reason.length() > REASON_MAX_LENGTH) {
            throw new ValidationFailedException(List.of(
                    new FieldViolation("reason", "reason must be at most " + REASON_MAX_LENGTH + " characters")));
        }
    }

    private static JobView toView(Job job) {
        return new JobView(
                job.getId(),
                job.getTitle(),
                job.getDescription(),
                job.getStatus(),
                job.getCreatedAt());
    }
}
