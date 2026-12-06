package com.fsm.api.entity;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards against drift between JobStatus and the ck_jobs_status CHECK constraint in
 * database/changelog/changes/001-create-jobs-table.sql. The list below is copied from that CHECK.
 * If a future changeset changes the CHECK, update this list and JobStatus together.
 */
class JobStatusTest {

    private static final List<String> CHECK_CONSTRAINT_VALUES = List.of(
            "DRAFT", "OPEN", "IN_REVIEW", "ASSIGNED", "IN_PROGRESS",
            "COMPLETION_PENDING", "COMPLETED", "CANCELLED", "EXPIRED", "DISPUTED");

    @Test
    void enumNamesMatchCheckConstraintInSameOrder() {
        List<String> names = Arrays.stream(JobStatus.values()).map(Enum::name).toList();

        assertThat(names).containsExactlyElementsOf(CHECK_CONSTRAINT_VALUES);
    }

    @Test
    void everyStatusFitsTheStatusColumnLength() {
        // status is VARCHAR(32) NOT NULL in the schema
        assertThat(Arrays.stream(JobStatus.values()).map(Enum::name))
                .allSatisfy(name -> assertThat(name.length()).isLessThanOrEqualTo(32));
    }
}
