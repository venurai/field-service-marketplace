package com.fsm.api.dto;

import com.fsm.api.entity.JobStatus;

import java.time.Instant;

/** Read model returned by JobService. Safe to return from services and, later, to expose at the API boundary. */
public record JobView(
        Long id,
        String title,
        String description,
        JobStatus status,
        Instant createdAt) {
}
