package com.fsm.api.service;

import com.fsm.api.dto.CreateJobCommand;
import com.fsm.api.dto.JobView;
import com.fsm.api.entity.Job;
import com.fsm.api.entity.JobStatus;
import com.fsm.api.repository.JobRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
class DefaultJobService implements JobService {

    static final int TITLE_MAX_LENGTH = 255;

    private final JobRepository jobs;
    private final Clock clock;

    DefaultJobService(JobRepository jobs, Clock clock) {
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    @Transactional
    public JobView create(CreateJobCommand command) {
        Objects.requireNonNull(command, "command");
        String title = command.title();
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title is required");
        }
        if (title.length() > TITLE_MAX_LENGTH) {
            throw new IllegalArgumentException("title must be at most " + TITLE_MAX_LENGTH + " characters");
        }
        Job job = new Job(title, command.description(), JobStatus.DRAFT, clock.instant());
        return toView(jobs.save(job));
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

    private static JobView toView(Job job) {
        return new JobView(
                job.getId(),
                job.getTitle(),
                job.getDescription(),
                job.getStatus(),
                job.getCreatedAt());
    }
}
