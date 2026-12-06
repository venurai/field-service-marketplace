--  Lock Database
UPDATE databasechangeloglock SET `LOCKED` = 1, LOCKEDBY = 'EXTIARNEV (192.168.1.50)', LOCKGRANTED = NOW() WHERE ID = 1 AND `LOCKED` = 0;

--  *********************************************************************
--  Update Database Script
--  *********************************************************************
--  Change Log: changelog/db.changelog-master.yaml
--  Ran at: 12/6/26, 5:31 PM
--  Against: fsm_local_user@localhost@jdbc:mysql://localhost:3306/fsm_local?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
--  Liquibase version: 4.33.0
--  *********************************************************************

--  Changeset changelog/changes/006-guard-job-status-history-no-update.sql::006-guard-job-status-history-no-update::db-agent
CREATE TRIGGER trg_job_status_history_no_update BEFORE UPDATE ON job_status_history FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_status_history is append-only';

INSERT INTO databasechangelog (ID, AUTHOR, FILENAME, DATEEXECUTED, ORDEREXECUTED, MD5SUM, `DESCRIPTION`, COMMENTS, EXECTYPE, CONTEXTS, LABELS, LIQUIBASE, DEPLOYMENT_ID) VALUES ('006-guard-job-status-history-no-update', 'db-agent', 'changelog/changes/006-guard-job-status-history-no-update.sql', NOW(), 6, '9:f3764a3499bcd8032ce22ea9374ab551', 'sql', '', 'EXECUTED', NULL, NULL, '4.33.0', '6596290348');

--  Changeset changelog/changes/007-guard-job-status-history-no-delete.sql::007-guard-job-status-history-no-delete::db-agent
CREATE TRIGGER trg_job_status_history_no_delete BEFORE DELETE ON job_status_history FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'job_status_history is append-only';

INSERT INTO databasechangelog (ID, AUTHOR, FILENAME, DATEEXECUTED, ORDEREXECUTED, MD5SUM, `DESCRIPTION`, COMMENTS, EXECTYPE, CONTEXTS, LABELS, LIQUIBASE, DEPLOYMENT_ID) VALUES ('007-guard-job-status-history-no-delete', 'db-agent', 'changelog/changes/007-guard-job-status-history-no-delete.sql', NOW(), 7, '9:a6b50c167aa0afc8128b02fc5823e408', 'sql', '', 'EXECUTED', NULL, NULL, '4.33.0', '6596290348');

--  Release Database Lock
UPDATE databasechangeloglock SET `LOCKED` = 0, LOCKEDBY = NULL, LOCKGRANTED = NULL WHERE ID = 1;

