package com.fsm.api.entity;

/**
 * Account roles. Names must match the ck_users_role CHECK constraint in
 * database/changelog/changes/003-create-users-table.sql (enforced by UserAccountTest).
 */
public enum UserRole {
    BUSINESS,
    ENGINEER,
    ADMIN
}
