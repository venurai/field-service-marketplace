--  Lock Database
UPDATE databasechangeloglock SET `LOCKED` = 1, LOCKEDBY = 'EXTIARNEV (192.168.1.50)', LOCKGRANTED = NOW() WHERE ID = 1 AND `LOCKED` = 0;

--  *********************************************************************
--  Update Database Script
--  *********************************************************************
--  Change Log: changelog/db.changelog-master.yaml
--  Ran at: 12/6/26, 2:44 PM
--  Against: fsm_local_user@localhost@jdbc:mysql://localhost:3306/fsm_local?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
--  Liquibase version: 4.33.0
--  *********************************************************************

--  Changeset changelog/changes/003-create-users-table.sql::003-create-users-table::db-agent
CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_email_lowercase CHECK (BINARY email = LOWER(email)),
    CONSTRAINT ck_users_role CHECK (role IN ('BUSINESS', 'ENGINEER', 'ADMIN')),
    CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE', 'DISABLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT INTO databasechangelog (ID, AUTHOR, FILENAME, DATEEXECUTED, ORDEREXECUTED, MD5SUM, `DESCRIPTION`, COMMENTS, EXECTYPE, CONTEXTS, LABELS, LIQUIBASE, DEPLOYMENT_ID) VALUES ('003-create-users-table', 'db-agent', 'changelog/changes/003-create-users-table.sql', NOW(), 3, '9:b7359deb3694250c830e2d3e2b3d35f1', 'sql', '', 'EXECUTED', NULL, NULL, '4.33.0', '6586263638');

--  Release Database Lock
UPDATE databasechangeloglock SET `LOCKED` = 0, LOCKEDBY = NULL, LOCKGRANTED = NULL WHERE ID = 1;

