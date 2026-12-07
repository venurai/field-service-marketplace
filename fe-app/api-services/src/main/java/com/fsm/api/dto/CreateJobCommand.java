package com.fsm.api.dto;

/**
 * Input for JobService.create. Status and timestamps are set by the service, never by the caller.
 * actorUserId is nullable until M7 fills it from the authenticated principal.
 */
public record CreateJobCommand(String title, String description, Long actorUserId) {
}
