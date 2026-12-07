package com.fsm.api.entity;

import org.junit.jupiter.api.Test;

import java.util.List;

import static com.fsm.api.entity.JobStatus.ASSIGNED;
import static com.fsm.api.entity.JobStatus.CANCELLED;
import static com.fsm.api.entity.JobStatus.COMPLETED;
import static com.fsm.api.entity.JobStatus.COMPLETION_PENDING;
import static com.fsm.api.entity.JobStatus.DISPUTED;
import static com.fsm.api.entity.JobStatus.DRAFT;
import static com.fsm.api.entity.JobStatus.EXPIRED;
import static com.fsm.api.entity.JobStatus.IN_PROGRESS;
import static com.fsm.api.entity.JobStatus.IN_REVIEW;
import static com.fsm.api.entity.JobStatus.OPEN;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The transition matrix from spec section 2.3, written out as the 18 allowed edges.
 * Every other pair of statuses (100 in total) must be rejected.
 */
class JobStatusTransitionTest {

    private static final List<JobStatus[]> ALLOWED_EDGES = List.of(
            new JobStatus[] {DRAFT, OPEN},
            new JobStatus[] {DRAFT, CANCELLED},
            new JobStatus[] {OPEN, IN_REVIEW},
            new JobStatus[] {OPEN, ASSIGNED},
            new JobStatus[] {OPEN, CANCELLED},
            new JobStatus[] {OPEN, EXPIRED},
            new JobStatus[] {IN_REVIEW, OPEN},
            new JobStatus[] {IN_REVIEW, ASSIGNED},
            new JobStatus[] {IN_REVIEW, CANCELLED},
            new JobStatus[] {ASSIGNED, IN_PROGRESS},
            new JobStatus[] {ASSIGNED, CANCELLED},
            new JobStatus[] {ASSIGNED, DISPUTED},
            new JobStatus[] {IN_PROGRESS, COMPLETION_PENDING},
            new JobStatus[] {IN_PROGRESS, CANCELLED},
            new JobStatus[] {IN_PROGRESS, DISPUTED},
            new JobStatus[] {COMPLETION_PENDING, COMPLETED},
            new JobStatus[] {COMPLETION_PENDING, IN_PROGRESS},
            new JobStatus[] {COMPLETION_PENDING, DISPUTED});

    private static final List<JobStatus> TERMINAL = List.of(COMPLETED, CANCELLED, EXPIRED, DISPUTED);

    @Test
    void matrixHasExactlyEighteenAllowedEdges() {
        assertThat(ALLOWED_EDGES).hasSize(18);
    }

    @Test
    void everyAllowedEdgeIsAccepted() {
        for (JobStatus[] edge : ALLOWED_EDGES) {
            assertThat(edge[0].canTransitionTo(edge[1]))
                    .as("%s -> %s", edge[0], edge[1])
                    .isTrue();
        }
    }

    @Test
    void everyOtherPairOfStatusesIsRejected() {
        int checked = 0;
        for (JobStatus from : JobStatus.values()) {
            for (JobStatus to : JobStatus.values()) {
                boolean expected = ALLOWED_EDGES.stream()
                        .anyMatch(edge -> edge[0] == from && edge[1] == to);
                assertThat(from.canTransitionTo(to))
                        .as("%s -> %s", from, to)
                        .isEqualTo(expected);
                checked++;
            }
        }
        assertThat(checked).isEqualTo(100);
    }

    @Test
    void selfTransitionsAreRejected() {
        for (JobStatus status : JobStatus.values()) {
            assertThat(status.canTransitionTo(status))
                    .as("%s -> %s", status, status)
                    .isFalse();
        }
    }

    @Test
    void terminalStatesHaveNoAllowedTargets() {
        for (JobStatus terminal : TERMINAL) {
            for (JobStatus to : JobStatus.values()) {
                assertThat(terminal.canTransitionTo(to))
                        .as("%s -> %s", terminal, to)
                        .isFalse();
            }
        }
    }

    @Test
    void nothingTransitionsIntoDraft() {
        for (JobStatus from : JobStatus.values()) {
            assertThat(from.canTransitionTo(DRAFT))
                    .as("%s -> DRAFT", from)
                    .isFalse();
        }
    }

    @Test
    void nullTargetIsRejected() {
        for (JobStatus from : JobStatus.values()) {
            assertThat(from.canTransitionTo(null)).isFalse();
        }
    }
}
