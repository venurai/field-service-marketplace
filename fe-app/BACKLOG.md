# BACKLOG

Parking lot for ideas. **Write ideas here instead of building them.**
Only the current milestone gets built. Everything else waits.

## How to use this file

1. New idea? Add one line under "Ideas" with today's date. Then go back to the current milestone.
2. Finished a milestone? Pick the next item from "Next up" and move it to "Current".
3. Never work on two milestones at once.

---

## Current milestone

- Refresh tokens and logout/revocation (after M5)
- Switch JWT signing to RS256 + Azure Key Vault before dev/prod
- Create the first ADMIN user (manual, no default password in changesets)
- Rate limiting on login and registration
- M6: job status transitions + job_status_history

**M4a: `api-services/` Spring Boot skeleton**

Done when all of these are true:
- [x] Generated from Spring Initializr (Java 21, Spring Boot 3, Maven, Web, Validation, Data JPA, MySQL driver)
- [x] **No Liquibase dependency**
- [x] Connects to local MySQL, password from an environment variable, not from a file
- [x] `spring.jpa.hibernate.ddl-auto` set to `validate` (or `none`), so the app never creates or changes tables
- [x] App starts and connects to `fsm_local`
- [x] Committed
**M3b: `database/` skeleton, first changeset validated and applied to local MySQL**

Done when all of these are true:
- [x] Local MySQL 8 is running with an empty database (e.g. `fsm_local`)
- [x] `database/` skeleton exists (one-time setup, see below) and has been checked by me
- [x] db-agent writes the first changeset (jobs table), and `validate` + `updateSQL` actually run
- [x] `/db-apply` flow completed for `local`: review, approve, I run the update myself
- [x] I can see the table in my own MySQL client (`SHOW TABLES;`)
- [x] Committed

### One-time setup checklist (main session does this, not an agent)

Say "one-time setup" so the orchestrator is allowed to do it directly. No mvn or DB commands during this step.

- [ ] `database/pom.xml`: Liquibase Maven plugin + MySQL driver only, no Spring
- [ ] `database/liquibase.properties`: local MySQL only, password from an environment variable
- [ ] `database/changelog/db.changelog-master.yaml`: `includeAll` on `changes/`
- [ ] Empty `database/changelog/changes/` folder
- [ ] `.gitignore` contains `database/liquibase.properties`
- [ ] Check: no password in any file, nothing points to dev

---

## Milestones

| Milestone | Goal | Status |
|---|---|---|
| M1 | Architect agent | Done |
| M2 | Orchestrator delegates to architect without being told | Test routing once, then done |
| M3a | db-agent writes changesets, approval flow and blocking work | Done |
| M3b | Skeleton + first changeset validated and applied to local | Done |
| M4a | `api-services/` Spring Boot skeleton (no Liquibase dependency) | In Progress |
| M4b | java-agent writes the first feature following architect guidance | Not started |

---

## Next up (in order)

- [ ] **Align agent files with the new layout** (`database/` and `api-services/`): `db-agent.md` and `db-apply.md` still use the old paths and old `mvn` command form
- [ ] **M2 check:** ask "Where should job assignment logic live?" with no agent name. Confirm it delegates to `architect`
- [ ] **Commit** M1 to M3b
- [ ] **M4a:** generate `api-services/` from Spring Initializr (Java 21, Spring Boot 3, Maven, Web, Validation, Data JPA, MySQL driver). **No Liquibase dependency.** Point it at local MySQL and confirm it starts
- [ ] **M4b:** create `java-agent` (limited tools, reads architect guidance first), then have it write the first feature (Job entity, repository, service) on the table from M3b

---

## Housekeeping (small fixes, do soon)

- [ ] Update docs/architecture.md: change PostgreSQL to MySQL, NUMERIC to DECIMAL and Flyway to Liquibase. The java-agent gets its guidance from the architect, and the architect reads this file, so a stale spec produces wrong code.
- [ ] Run the M2 routing check that's still open. Ask "Where should the Job entity live?" with no agent name, and confirm Claude delegates to architect.
- [ ] Decide on `settings.json`: keep `ask` for `update`/`rollback` (Claude runs them after I click approve), or move them to `deny` (I run everything in my own terminal). `CLAUDE.md` and `/db-apply` currently say Claude never applies changes
- [ ] After the skeleton exists, test that `mvn -f database/pom.xml liquibase:updateSQL` runs without a prompt, and that other flag orders (`--file`, `-q`) are handled as expected
- [ ] Make sure the Liquibase config points to **local only**, with the password from an environment variable. Dev credentials must never be readable by Claude
- [ ] If the db-agent can't run `mvn` because of the `Bash(...)` patterns in its `tools:` line, switch to `Bash` in `tools:` plus the allow rules in `settings.json`
- [ ] Fill in the remaining `TODO` commands in `CLAUDE.md` (apply to dev, build backend, run tests, run frontend)
- [ ] Create `.gitignore` if it does not exist yet

---

## Decisions needed (do not assume answers)

From the project spec. Ask before any agent builds on them.

- [ ] Auth provider
- [ ] Organization model
- [ ] Fee rounding policy and currency
- [ ] Completion evidence (what proves a job is done)
- [ ] Search and location granularity
- [ ] Azure topology
- [ ] Seed data context: `context:dev` only, or also local (e.g. `local or dev`)?
- [ ] "One active assignee per job" in MySQL (no partial indexes): generated column plus unique index, or another approach?
- [ ] How do I apply changesets to `dev`? Separate config file that Claude cannot read, run only from my terminal

---

## Ideas (parked, not scheduled)

- Wrapper script (e.g. `database/apply.ps1 <env>`) so Claude can run an approved changeset, with the approval check built into the script
- More agents, one at a time, as the spec calls for them (per-module Java agents, frontend, testing, review, DevOps)
- Split `java-agent` into per-module agents once one agent gets too broad
- Custom orchestrator with the Claude Agent SDK (only if the CLI orchestration stops being enough)
- Hook that blocks edits to existing changesets
- Staging and prod environments (not set up yet; only `local` and `dev` exist)
- Create `frontend/`, `contracts/`, `infra/` and `.github/` only when needed
- Skills (.claude/skills/<name>/SKILL.md), after M4b: liquibase-changeset, spring-module, api-error-format. Create one when the same instructions repeat across agents or CLAUDE.md gets too long.

_Add new ideas above this line, with the date._

---

## Done

- [x] M1: architect agent registered and answering from the spec
- [x] `/ask-architect` command to talk to the agent directly
- [x] `CLAUDE.md` orchestrator file (updated for `database/` and `api-services/`)
- [x] `architect.md` updated to read `api-services/` and `database/`
- [x] `settings.json` updated to the `mvn -f database/pom.xml` form
- [x] M3a: db-agent and `/db-apply` approval flow