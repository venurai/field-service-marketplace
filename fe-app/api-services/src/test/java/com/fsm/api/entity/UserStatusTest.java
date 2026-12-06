package com.fsm.api.entity;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards against drift between UserStatus and the ck_users_status CHECK constraint in
 * database/changelog/changes/003-create-users-table.sql. The list below is copied from that CHECK.
 */
class UserStatusTest {

    private static final List<String> CHECK_CONSTRAINT_VALUES = List.of("ACTIVE", "DISABLED");

    @Test
    void enumNamesMatchCheckConstraintInSameOrder() {
        List<String> names = Arrays.stream(UserStatus.values()).map(Enum::name).toList();

        assertThat(names).containsExactlyElementsOf(CHECK_CONSTRAINT_VALUES);
    }
}
