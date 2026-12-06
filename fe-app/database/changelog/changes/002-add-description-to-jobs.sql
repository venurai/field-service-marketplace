--liquibase formatted sql

--changeset db-agent:002-add-description-to-jobs
ALTER TABLE jobs ADD COLUMN description TEXT NULL;
--rollback ALTER TABLE jobs DROP COLUMN description;
