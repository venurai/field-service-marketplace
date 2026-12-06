package com.fsm.api.entity;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards against drift between UserRole and the ck_users_role CHECK constraint in
 * database/changelog/changes/003-create-users-table.sql. The list below is copied from that CHECK.
 */
class UserRoleTest {

    private static final List<String> CHECK_CONSTRAINT_VALUES = List.of("BUSINESS", "ENGINEER", "ADMIN");

    @Test
    void enumNamesMatchCheckConstraintInSameOrder() {
        List<String> names = Arrays.stream(UserRole.values()).map(Enum::name).toList();

        assertThat(names).containsExactlyElementsOf(CHECK_CONSTRAINT_VALUES);
    }
}
