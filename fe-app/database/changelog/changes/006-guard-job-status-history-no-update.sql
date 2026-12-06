--liquibase formatted sql

--changeset db-agent:006-guard-job-status-history-no-update
CREATE TRIGGER trg_job_status_history_no_update BEFORE UPDATE ON job_status_history FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_status_history is append-only';
--rollback DROP TRIGGER IF EXISTS trg_job_status_history_no_update;
