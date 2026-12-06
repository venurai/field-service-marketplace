--  Lock Database
UPDATE databasechangeloglock SET `LOCKED` = 1, LOCKEDBY = 'EXTIARNEV (192.168.1.50)', LOCKGRANTED = NOW() WHERE ID = 1 AND `LOCKED` = 0;

--  *********************************************************************
--  Update Database Script
--  *********************************************************************
--  Change Log: changelog/db.changelog-master.yaml
--  Ran at: 12/5/26, 9:31 PM
--  Against: fsm_local_user@localhost@jdbc:mysql://localhost:3306/fsm_local?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
--  Liquibase version: 4.33.0
--  *********************************************************************

--  Changeset changelog/changes/001-create-jobs-table.sql::001-create-jobs-table::db-agent
CREATE TABLE jobs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_jobs PRIMARY KEY (id),
    CONSTRAINT ck_jobs_status CHECK (status IN ('DRAFT', 'OPEN', 'IN_REVIEW', 'ASSIGNED', 'IN_PROGRESS', 'COMPLETION_PENDING', 'COMPLETED', 'CANCELLED', 'EXPIRED', 'DISPUTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO databasechangelog (ID, AUTHOR, FILENAME, DATEEXECUTED, ORDEREXECUTED, MD5SUM, `DESCRIPTION`, COMMENTS, EXECTYPE, CONTEXTS, LABELS, LIQUIBASE, DEPLOYMENT_ID) VALUES ('001-create-jobs-table', 'db-agent', 'changelog/changes/001-create-jobs-table.sql', NOW(), 1, '9:359232871ff67723f297940445c6ebcd', 'sql', '', 'EXECUTED', NULL, NULL, '4.33.0', '6524285647');

--  Release Database Lock
UPDATE databasechangeloglock SET `LOCKED` = 0, LOCKEDBY = NULL, LOCKGRANTED = NULL WHERE ID = 1;

