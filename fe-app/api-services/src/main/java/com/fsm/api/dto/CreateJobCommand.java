package com.fsm.api.dto;

/** Input for JobService.create. Status and timestamps are set by the service, never by the caller. */
public record CreateJobCommand(String title, String description) {
}
