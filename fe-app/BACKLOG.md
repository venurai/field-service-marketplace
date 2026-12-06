# BACKLOG

Parking lot for ideas. **Write ideas here instead of building them.**
Only the current milestone gets built. Everything else waits.

## How to use this file

1. New idea? Add one line under "Ideas" with today's date. Then go back to the current milestone.
2. Finished a milestone? Pick the next item from "Next up" and move it to "Current".
3. Never work on two milestones at once.

---

## Current milestone

**M5: JWT authentication (app-issued tokens)**

Decisions (record them in `docs/architecture/adr/0001-jwt-authentication.md`):
- App-issued JWT with Spring Security + Nimbus (resource server). No custom crypto, no hand-written JWT filter
- HS256 for now, secret from env var `FSM_JWT_SECRET`. Access token 30 minutes. No refresh tokens yet
- One role per user, stored as a `role` column on `users` (BUSINESS / ENGINEER / ADMIN, CHECK constraint). No `user_roles` table for now
- Registration accepts only BUSINESS or ENGINEER. ADMIN is created manually later
- Public: `POST /api/v1/auth/register`, `POST /api/v1/auth/login`, health. Everything else needs a token
- Errors: `code`, `message`, `correlationId`, `fieldErrors`. 401 also sends `WWW-Authenticate: Bearer`
- Login failure is one generic 401. Duplicate email is 409
- Known limitation: a disabled account keeps access until its token expires (30 minutes)
- Passwords: BCrypt, minimum length 10. Email unique and lowercase. Status ACTIVE / DISABLED
- New dependencies approved: `spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server`, `spring-security-test` (test scope)

Work, in order:
- [x] Architect guidance received (class placement, endpoints, 401/403 format)
- [ ] Send the decisions to the orchestrator: update `CLAUDE.md` (milestone M5, `common/` in layer list, `FSM_JWT_SECRET` rule), write ADR 0001, update `docs/architecture.md` section 13 and section 7
- [ ] Review the diff, then commit the docs on their own
- [ ] db-agent: ONE changeset for `users`. Review it myself (unique email, CHECKs, `DATETIME(6)`, rollback, no default admin)
- [ ] `/db-apply` to `local`, I run the update myself, check `DESCRIBE users;`
- [ ] `FSM_JWT_SECRET` set as an environment variable (local only), new terminal, Claude restarted
- [ ] java-agent: `UserAccount`, `UserRole`, `UserRepository`, `AuthService` + `DefaultAuthService`, `JwtService`, `SecurityConfig`, `AuthController`, `UserController`, DTOs, problem response type in `common/`
- [ ] Tests: Mockito for services; security tests (no token 401, wrong role 403, valid token 200, ADMIN registration rejected)
- [ ] `/verify-backend` passes, then I start the app and try register, login and `GET /api/v1/users/me` by hand
- [ ] `users.password_hash` holds a hash, never plain text
- [ ] Committed

---

## Milestones

| Milestone | Goal | Status |
|---|---|---|
| M1 | Architect agent | Done |
| M2 | Orchestrator delegates to architect without being told | Test routing once, then done |
| M3a | db-agent writes changesets, approval flow and blocking work | Done |
| M3b | `database/` skeleton + first changeset applied to local | Done |
| M4a | `api-services/` Spring Boot skeleton (no Liquibase dependency) | Done |
| M4b | java-agent writes the first feature (Job entity, repository, service) | Done |
| M5 | JWT authentication | In progress |
| M6 | Job status transitions + `job_status_history` | Not started |
| M7 | Jobs controller + owner column on jobs (needs M5) | Not started |

---

## Next up (in order)

- [ ] **M5** (above)
- [ ] **M6:** architect lists the allowed transitions from the spec, db-agent writes `job_status_history`, I apply it, java-agent adds the transition method (same transaction as the history row) with tests
- [ ] **M7:** add the owner column to `jobs` (db-agent), then the jobs controller with ownership checks from the authenticated principal
- [ ] After M5: skills (`liquibase-changeset`, `spring-module`, `api-error-format`) for instructions that now repeat across agents

---

## Housekeeping (small fixes, do soon)

- [ ] Push to a private GitHub repo (`git remote -v` first)
- [ ] Run the M2 routing check: ask "Where should job status transition rules live?" with no agent name, and confirm it delegates to `architect`
- [ ] Decide on `settings.json`: keep `ask` for `update`/`rollback` (Claude runs them after I click approve), or move them to `deny` (I run everything in my own terminal). `CLAUDE.md` and `/db-apply` currently say Claude never applies changes
- [ ] Check what happened to changeset `002` (the `description` test column): applied, kept, or deleted?
- [ ] Verify `.gitignore` contains `database/liquibase.properties`, and `git ls-files | Select-String "liquibase.properties|\.env"` prints nothing
- [ ] Test that `mvn -f database/pom.xml liquibase:updateSQL` runs without a permission prompt, and how other flag orders (`--file`, `-q`) are handled
- [ ] If the db-agent or java-agent cannot run `mvn` because of the `Bash(...)` patterns in its `tools:` line, switch to `Bash` in `tools:` plus the allow rules in `settings.json`
- [ ] Fill in the remaining `TODO` commands in `CLAUDE.md` (apply to dev, run frontend) and confirm the backend build/test/run commands are there

---

## Decisions needed (do not assume answers)

From the project spec. Ask before any agent builds on them.

- [x] Auth provider: app-issued JWT, Spring Security + Nimbus, HS256 for now (see M5 and ADR 0001)
- [ ] Anonymous access: may `GET /jobs`, `GET /jobs/{id}`, `GET /engineers`, `GET /skills` be called without a token? (decide with M7)
- [ ] Organization model
- [ ] Fee rounding policy and currency
- [ ] Completion evidence (what proves a job is done)
- [ ] Search and location granularity
- [ ] Azure topology
- [ ] Seed data context: `context:dev` only, or also local (e.g. `local or dev`)?
- [ ] "One active assignee per job" in MySQL (no partial indexes): generated column plus unique index, or another approach?
- [ ] How do I apply changesets to `dev`? Separate config file that Claude cannot read, run only from my terminal
- [ ] Integration test database. Architect recommends Testcontainers MySQL that applies `database/` changesets (needs Docker, new dependency, ideally CI). Rejected: a hand-copied DDL (drifts from `database/`). Needed when repository integration tests start

---

## Ideas (parked, not scheduled)

- Refresh tokens and logout/revocation (after M5)
- Switch JWT signing to RS256 + Azure Key Vault before dev/prod
- Create the first ADMIN user (manual, no default password in changesets)
- Rate limiting on login and registration
- Separate data-only DB user for the app in dev (SELECT, INSERT, UPDATE, DELETE); keep the schema-changing user for Liquibase only
- Debug agent (`debugger`), after M6: read-only, reads error output and `docs/troubleshooting.md`, proposes a fix as a diff, waits for my approval. Never touches credentials or applied changesets
- Wrapper script (e.g. `database/apply.ps1 <env>`) so Claude can run an approved changeset, with the approval check built into the script
- More agents, one at a time, as the spec calls for them (profiles, messaging, reviews, payments, admin, frontend)
- Split `java-agent` into per-domain agents once one agent gets too broad
- Custom orchestrator with the Claude Agent SDK (only if the CLI orchestration stops being enough)
- Hook that blocks edits to existing changesets
- Architecture test (ArchUnit) so "a service never uses another domain's repository" is enforced by the build
- Staging and prod environments (not set up yet; only `local` and `dev` exist)
- Create `frontend/`, `contracts/`, `infra/` and `.github/` only when needed

_Add new ideas above this line, with the date._

---

## Done

- [x] M1: architect agent registered and answering from the spec
- [x] `/ask-architect` command to talk to the agent directly
- [x] `CLAUDE.md` orchestrator file (updated for `database/` and `api-services/`)
- [x] `architect.md` updated to read `api-services/` and `database/`
- [x] `settings.json` updated to the `mvn -f database/pom.xml` form
- [x] M3a: db-agent and `/db-apply` approval flow
- [x] M3b: `database/` skeleton (Liquibase + MySQL, local), connection tested, `jobs` table applied to local
- [x] M4a: `api-services/` Spring Boot skeleton, starts and validates against `fsm_local`
- [x] M4b: `Job` entity, repository, service, tests; code reorganized into layer packages
- [x] `java-agent` and `/verify-backend` added
- [x] `docs/architecture.md` updated: MySQL 8, Liquibase, layer packages (section 4.3)
- [x] `docs/troubleshooting.md` started