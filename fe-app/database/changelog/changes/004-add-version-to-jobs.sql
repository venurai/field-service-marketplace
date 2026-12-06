--liquibase formatted sql

--changeset db-agent:004-add-version-to-jobs
ALTER TABLE jobs ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
--rollback ALTER TABLE jobs DROP COLUMN version;
