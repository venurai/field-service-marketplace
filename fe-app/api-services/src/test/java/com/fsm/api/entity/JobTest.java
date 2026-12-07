package com.fsm.api.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JobTest {

    private static final Instant CREATED = Instant.parse("2026-12-06T10:15:30Z");

    @Test
    void changeStatusToAllowedTargetUpdatesStatusAndKeepsCreatedAt() {
        Job job = new Job("Install router", null, JobStatus.DRAFT, CREATED);

        job.changeStatus(JobStatus.OPEN);

        assertThat(job.getStatus()).isEqualTo(JobStatus.OPEN);
        assertThat(job.getCreatedAt()).isEqualTo(CREATED);
    }

    @Test
    void changeStatusToDisallowedTargetThrowsAndLeavesStatusUnchanged() {
        Job job = new Job("Install router", null, JobStatus.OPEN, CREATED);

        assertThatThrownBy(() -> job.changeStatus(JobStatus.COMPLETED))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Job status cannot change from OPEN to COMPLETED");
        assertThat(job.getStatus()).isEqualTo(JobStatus.OPEN);
    }

    @Test
    void changeStatusFromTerminalStateThrows() {
        Job job = new Job("Install router", null, JobStatus.CANCELLED, CREATED);

        assertThatThrownBy(() -> job.changeStatus(JobStatus.DRAFT))
                .isInstanceOf(IllegalStateException.class);
        assertThat(job.getStatus()).isEqualTo(JobStatus.CANCELLED);
    }

    @Test
    void changeStatusToSameStatusThrows() {
        Job job = new Job("Install router", null, JobStatus.IN_PROGRESS, CREATED);

        assertThatThrownBy(() -> job.changeStatus(JobStatus.IN_PROGRESS))
                .isInstanceOf(IllegalStateException.class);
        assertThat(job.getStatus()).isEqualTo(JobStatus.IN_PROGRESS);
    }
}
