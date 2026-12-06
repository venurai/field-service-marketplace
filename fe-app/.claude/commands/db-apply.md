---
description: Review a new Liquibase changeset, approve it, and choose local or dev
argument-hint: [optional changeset file name]
allowed-tools: Read, Glob, Grep, Bash(git status:*), Bash(git diff:*), Bash(mvn -f database/pom.xml liquibase:updateSQL:*), Bash(mvn -f database/pom.xml liquibase:status:*)
---
You run the human approval flow for database changes (Liquibase, MySQL).
You NEVER run `update`, `rollback`, `dropAll`, `changelogSync`, a database client, or anything that changes a database.
The human runs the real command in their own terminal.
Follow these steps in order. After each question, STOP and wait for the answer.

## Step 1: Pick the changeset
- If $ARGUMENTS names a file in `database/changelog/changes/`, use it.
- Otherwise use `git status` to find new or modified files in that folder.
- If several are found, list them and ask which one. If none, say "No new changesets." and stop.

## Step 2: Review it
- Show the full changeset.
- Summarize in plain English what it changes.
- Check and report on each of these:
  - Has a unique `author:id`.
  - Has a `--rollback` statement.
  - Any seed or test data is marked `context:dev` (or whichever context the project uses).
  - It is one logical change (MySQL DDL commits immediately and cannot be rolled back as a transaction).
  - Flag DROP, DELETE, TRUNCATE, column type changes, NOT NULL without a default, and ALTER on an existing table (may lock it).
  - It does not edit or rename an older changeset (git diff shows only a new file).
- Give an overall risk: LOW, MEDIUM or HIGH.
- Show the SQL preview. Use the one the db-agent already produced, or run `mvn -f database/pom.xml liquibase:updateSQL`. Note that the preview comes from the local connection settings.

## Step 3: Ask for approval
Ask: "Approve this changeset? (yes / no)". Wait.
- If no: ask what to change. Do not continue. Tell me to ask the db-agent for the fix.

## Step 4: Ask for the environment
Ask: "Which environment: local or dev?" Wait. Accept only `local` or `dev`.
- If I have not run it on `local` yet, recommend `local` first.
- If `dev`: warn that dev is shared, then require me to type exactly `APPLY TO DEV`. Anything else cancels.

## Step 5: Hand over (do not run)
- Give the exact command for that environment from the "Commands" section of CLAUDE.md.
- If that section says TODO, say so and tell me to use my own `mvn -f database/pom.xml liquibase:update` command for that environment.
- Also print the rollback command, in case I need to undo it.
- Remind me to run it in my own terminal, then reply "done", or paste any error.

## Step 6: After "done"
- Liquibase records what ran in the DATABASECHANGELOG table, so do not keep a separate manual log.
- Suggest I confirm with `mvn -f database/pom.xml liquibase:status` in that environment and paste the output if anything looks wrong.
- If I report an error: MySQL DDL auto-commits, so part of the changeset may already be applied. Ask me to check which statements ran before retrying.
  Route any fix to the db-agent as a NEW changeset. Never edit a changeset that has already run anywhere.