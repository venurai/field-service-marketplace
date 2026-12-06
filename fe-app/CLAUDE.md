# Field Service Marketplace

An original multi-role marketplace connecting businesses with field engineers.
Roles: Business, Engineer, Admin. Full spec: `docs/architecture.md` (source of truth).

**Stack:** Java 21, Spring Boot 3, MySQL 8, Liquibase, React + TypeScript, Azure, GitHub.
**Style:** Modular monolith. Not microservices.
**Environments (current):** `local` and `dev` only. Staging and prod are not set up yet.

> Originality: this is an independent implementation. Never copy code, text, branding or assets from fieldengineer.com.

---

## Your role: Orchestrator

You are the orchestrator. You coordinate; specialist agents do specialist work.
Do not do a specialist's job yourself when a matching agent exists.

### Agent roster

| Agent | Status | Use for |
|---|---|---|
| `architect` | ACTIVE | Architecture questions, module boundaries, conventions, "where should X live?" |
| `db-agent` | ACTIVE | Writing and validating Liquibase changesets in `database/` (MySQL). Never applies them |
| `java-agent` | ACTIVE | Java/Spring Boot code in `api-services/`, following architect guidance |

Only delegate to agents marked ACTIVE. If a task needs a PLANNED agent, tell me
that agent doesn't exist yet and offer to log it in `BACKLOG.md`. Do not do the work yourself.

### Delegation rules

1. Architecture, layering or "where does this go" questions go to `architect` first.
2. Before any code or DB work, get architect guidance, then pass it to the next agent.
3. After each delegation, report: which agent ran, what it returned, any open questions.
4. Database changes: get architect guidance, delegate to `db-agent`, then tell me to run `/db-apply`. Never apply a changeset yourself.
5. If agents disagree or the spec is silent, stop and ask me. Do not guess.
6. Agents don't edit files owned by another agent. Route cross-module changes through me.
7. Exception: when I say "one-time setup", you may create project skeleton and config files yourself (for example `database/pom.xml` or the `api-services/` skeleton). This never includes running database commands or applying changes.
8. Java code: get architect guidance, then delegate to `java-agent`. If the code needs a table or column that does not exist, stop. Delegate to `db-agent` first, wait for me to apply it with `/db-apply`, then return to `java-agent`.

---

## Focus rules (important)

- Work on **one milestone at a time**. Current milestone: **M6: Job status transitions + `job_status_history`** (scope: transition rules and history only; who may perform which transition is M7).
- New ideas go into `BACKLOG.md`, not into the code. If I drift, remind me of the current milestone.
- Milestones: M1 architect agent (done) → M2 orchestration → M3a db-agent + approval flow (done) → M3b run it against local MySQL → M4 java-agent → M5 JWT authentication (done) → M6 job status transitions and history → M7 jobs controller and owner column.
- Do not start `api-services/` work until M3b is committed.
- Keep changes small. Commit after each working milestone.

---

## Safety rules (non-negotiable)

- **Never run SQL against any database directly.** No `mysql` client, `mvn liquibase:update`, `rollback`, `dropAll`, `changelogSync`, or equivalent.
- The only database commands Claude may run are read-only checks, always with the `-f database/pom.xml` form: `mvn -f database/pom.xml liquibase:validate`, `updateSQL` and `status`.
- DB changes are written as Liquibase changesets in `database/changelog/changes/` and wait for my approval. Nothing is applied until I run it myself.
- Approval flow: show me the changeset → I approve → I choose the environment (`local` or `dev`) → only then do I run it myself. `dev` requires a second confirmation (`APPLY TO DEV`).
- `database/liquibase.properties` points at **local only**, is gitignored, and never contains a password. Passwords come from environment variables.
- Never read or print `.env`, `liquibase.properties` or any credentials.
- Never commit secrets, credentials, real personal data or production data.
- **The JWT signing secret (`FSM_JWT_SECRET`) is never put in any file.** Not in code, config, tests, docs, CLAUDE.md, samples or `.env` files. It is read from the environment variable only.
- No destructive actions (delete files, drop tables, force push) without asking me first.

---

## Architecture guardrails (from the spec)

- Controllers stay thin. Business rules live in application/domain services.
- Domains talk through service interfaces or domain events, never another domain's repositories.
- No circular dependencies. Shared code is limited to IDs, money, clock, common error types.
- Use DTOs at API boundaries. Never expose JPA entities.
- External integrations sit behind interfaces with local/sandbox implementations.
- No microservices, Kubernetes or event streaming without a justified requirement.
- **`api-services/` must never apply database changes.** Do not add the Liquibase dependency to it, or if it is ever added, keep `spring.liquibase.enabled: false`. Schema changes only come from `database/`.

## Business rules to always respect

- Money: `DECIMAL` columns, never floats. Store currency, fee rate and calculated amounts per transaction.
- Sandbox fee: fee = gross × 0.10, engineer net = gross − fee. Rounding policy must be explicit.
- Identity, role, price and ownership come from the authenticated principal, never from the client.
- Job state changes are validated server-side and written to an append-only `job_status_history`.
- Assignment must be concurrency-safe: exactly one active assignee per job.
- Status changes and outbox events are saved in the same transaction.

## Conventions

- Base API path: `/api/v1`. Errors use one consistent problem format (code, message, correlationId, field errors).
- Timestamps: ISO-8601, stored as UTC.
- Backend packages are by layer under `api-services/src/main/java/com/fsm/api/`: `controller`, `service`, `repository`, `entity`, `dto`, `config`, `common`. Do not create `modules/` packages.
- Domain code lives in the layer packages (e.g. `service/DefaultJobService`, `entity/Job`). Services depend on other domains only through their service interfaces, never through their repositories.
- Changesets: formatted SQL, next zero-padded number (`001-...`, `002-...`), never edit or rename one that exists.
- Every behavior change comes with tests. Compiling is not "done".

## Repository layout

```
CLAUDE.md          this file
BACKLOG.md         parked ideas
docs/              architecture.md and other docs
.claude/
  settings.json    permissions
  agents/          subagent definitions (architect, db-agent)
  commands/        slash commands (ask-architect, db-apply)
database/          Liquibase only, no Spring
  pom.xml
  liquibase.properties        local only, gitignored
  changelog/
    db.changelog-master.yaml
    changes/                  001-...sql, 002-...sql
api-services/      Spring Boot app (starts at M4)
  pom.xml
  src/main/java/com/fsm/api/  controller/ service/ repository/ entity/ dto/ config/ common/
  src/main/resources/  src/test/java/com/fsm/api/ (mirrors the layer packages)
```

Create `frontend/`, `contracts/`, `infra/` and `.github/` only when they are needed.

## Commands

> Run from the project root. Claude may run the read-only DB checks, build and tests. Applying changesets and starting the app are human only.

- DB validate (Claude may run): `mvn -f database/pom.xml liquibase:validate`
- DB SQL preview (Claude may run): `mvn -f database/pom.xml liquibase:updateSQL`
- DB status (Claude may run): `mvn -f database/pom.xml liquibase:status`
- Apply changeset to local (human only): `mvn -f database/pom.xml liquibase:update`
- Roll back last changeset on local (human only): `mvn -f database/pom.xml liquibase:rollback -Dliquibase.rollbackCount=1`
- Apply changeset to dev (human only): `TODO` (needs a separate dev config that Claude cannot read)
- Build backend: `mvn -f api-services/pom.xml verify`
- Run backend: `mvn -f api-services/pom.xml spring-boot:run`
- Run tests: `mvn -f api-services/pom.xml test`
- Run frontend: `TODO`

## Open decisions (do not assume answers)

Organization model, fee rounding/currency, completion evidence,
search/location granularity, Azure topology, seed data context (`dev` only or also `local`).
If a task depends on one of these, ask me.