--liquibase formatted sql

-- job_status_history is append-only (no updated_at). created_at has no default: the application supplies the UTC instant.
-- The index is dropped together with the table, so the rollback needs no separate statement.
--changeset db-agent:005-create-job-status-history-table
CREATE TABLE job_status_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    job_id BIGINT NOT NULL,
    old_status VARCHAR(32) NULL,
    new_status VARCHAR(32) NOT NULL,
    actor_user_id BIGINT NULL,
    reason VARCHAR(255) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_job_status_history PRIMARY KEY (id),
    CONSTRAINT fk_job_status_history_job FOREIGN KEY (job_id) REFERENCES jobs (id),
    CONSTRAINT fk_job_status_history_actor FOREIGN KEY (actor_user_id) REFERENCES users (id),
    CONSTRAINT ck_job_status_history_old_status CHECK (old_status IS NULL OR old_status IN ('DRAFT', 'OPEN', 'IN_REVIEW', 'ASSIGNED', 'IN_PROGRESS', 'COMPLETION_PENDING', 'COMPLETED', 'CANCELLED', 'EXPIRED', 'DISPUTED')),
    CONSTRAINT ck_job_status_history_new_status CHECK (new_status IN ('DRAFT', 'OPEN', 'IN_REVIEW', 'ASSIGNED', 'IN_PROGRESS', 'COMPLETION_PENDING', 'COMPLETED', 'CANCELLED', 'EXPIRED', 'DISPUTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE INDEX idx_job_status_history_job_created ON job_status_history (job_id, created_at);
--rollback DROP TABLE job_status_history;
