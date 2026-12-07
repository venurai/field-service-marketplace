package com.fsm.api.dto;

import com.fsm.api.entity.JobStatus;

/**
 * Input for JobService.transition. The current status is read from the database, never from the caller.
 * actorUserId is nullable until M7 fills it from the authenticated principal. reason is optional.
 */
public record TransitionJobCommand(Long jobId, JobStatus target, Long actorUserId, String reason) {
}
