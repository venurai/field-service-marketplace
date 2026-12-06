package com.fsm.api.entity;

/**
 * Account states. Names must match the ck_users_status CHECK constraint in
 * database/changelog/changes/003-create-users-table.sql (enforced by UserAccountTest).
 */
public enum UserStatus {
    ACTIVE,
    DISABLED
}
