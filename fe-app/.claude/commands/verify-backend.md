---
description: Run the api-services tests and report the result (read-only, fixes nothing)
allowed-tools: Read, Glob, Grep, Bash(mvn -f api-services/pom.xml test:*)
---
Run the backend tests and report. Do NOT edit any files. Do NOT try to fix failures.

1. Run: `mvn -f api-services/pom.xml test`
2. Report:
   - PASS or FAIL
   - Tests run, failed, errors, skipped
   - Whether the Spring context test (for example `ApiServicesApplicationTests.contextLoads`) ran and passed. It starts the app and validates the entities against the real local database.
3. If something failed:
   - Quote the key error line.
   - Classify it:
     - Database connection or `Access denied`: probably `FSM_DB_PASSWORD` is not visible, or MySQL is not running.
     - Schema validation (missing table or column, wrong type): an entity does not match the database. Name the entity and the column.
     - Test or code failure: name the test and the likely cause.
   - Give a one-line suggested next step. Do not apply it.
4. Do not start the app and do not run any database command.