package com.fsm.api.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JobStatusHistoryTest {

    private static final Instant NOW = Instant.parse("2026-12-06T10:15:30Z");

    @Test
    void constructorKeepsAllFields() {
        JobStatusHistory row = new JobStatusHistory(5L, JobStatus.OPEN, JobStatus.ASSIGNED, 9L, "Best fit", NOW);

        assertThat(row.getJobId()).isEqualTo(5L);
        assertThat(row.getOldStatus()).isEqualTo(JobStatus.OPEN);
        assertThat(row.getNewStatus()).isEqualTo(JobStatus.ASSIGNED);
        assertThat(row.getActorUserId()).isEqualTo(9L);
        assertThat(row.getReason()).isEqualTo("Best fit");
        assertThat(row.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void creationRowAllowsNullOldStatusNullActorAndNullReason() {
        JobStatusHistory row = new JobStatusHistory(5L, null, JobStatus.DRAFT, null, null, NOW);

        assertThat(row.getOldStatus()).isNull();
        assertThat(row.getActorUserId()).isNull();
        assertThat(row.getReason()).isNull();
    }

    @Test
    void constructorRejectsMissingRequiredFields() {
        assertThatThrownBy(() -> new JobStatusHistory(null, null, JobStatus.DRAFT, null, null, NOW))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("jobId");
        assertThatThrownBy(() -> new JobStatusHistory(5L, null, null, null, null, NOW))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("newStatus");
        assertThatThrownBy(() -> new JobStatusHistory(5L, null, JobStatus.DRAFT, null, null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("createdAt");
    }
}
