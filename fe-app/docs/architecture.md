# PROJECT DEVELOPMENT DOCUMENT

Agent-Driven Build of a Field Service Marketplace

An original, multi-role marketplace connecting businesses with qualified field engineers.


| DOCUMENT CONTROL \| DETAIL |
| --- \| --- |
| Version \| 1.0 |
| Date \| December 2026 |
| Status \| Proposed development baseline |
| Technology \| Java 21 • Spring Boot 3 • React • TypeScript • MySQL 8 • Azure • GitHub |
| Delivery model \| 10 Claude Code subagents coordinated by a human technical lead |
| Product reference \| FieldEngineer.com — high-level market/category reference only |

IMPORTANT ORIGINALITY NOTE

This project is an independent implementation. The reference website is used only to understand the broad marketplace category and user problems. Do not copy its source code, page text, visual identity, branding, assets, or proprietary workflows.


## Document guide

- 1. Purpose, vision and scope
- 2. Product roles and core journeys
- 3. Functional requirements and acceptance criteria
- 4. Proposed solution architecture
- 5. Ten-agent operating model
- 6. Agent execution sequence and handoffs
- 7. Data model and domain boundaries
- 8. API and integration conventions
- 9. Security, privacy and compliance
- 10. Quality strategy and definition of done
- 11. Azure deployment and operations
- 12. Proposed delivery roadmap
- 13. Risks, assumptions and decisions required
- Appendix A. Suggested repository structure
- Appendix B. Reference and terminology

## 1. Purpose, vision and scope

This document defines a practical development baseline for building an original field-service marketplace with a coordinated team of ten Claude Code subagents. It explains what the product must do, how the software is structured, what each agent owns, what artifacts agents exchange, and how work is validated before integration.


### 1.1 Product vision

Enable businesses to publish field-service work, discover qualified engineers, review applications, assign work, communicate, complete jobs, and process transparent sandbox payments. Engineers can build profiles, present skills and experience, find relevant jobs, apply, complete assigned work, and receive ratings.


### 1.2 MVP scope


| Capability \| MVP expectation |
| --- \| --- |
| Identity and roles \| Business, Engineer and Admin roles; registration, sign-in, authorization and account status. |
| Engineer profiles \| Profile details, skills, experience, service locations, availability and indicative rates. |
| Jobs \| Create, edit, publish, search, filter, view and manage job postings. |
| Applications and assignment \| Engineers apply; businesses review applications and assign one engineer; prevent conflicting assignments. |
| Job lifecycle \| Track job status with validated state transitions and an auditable history. |
| Messaging \| Job-scoped conversations between the business and assigned/applicant engineer. |
| Ratings and reviews \| Allow eligible participants to submit a rating and review after job completion. |
| Sandbox payments \| Record a simulated payment and deduct a 10% engineer-side platform fee; no real-money movement in MVP. |
| Notifications \| In-app and email-ready notification events for key marketplace activities. |
| Admin dashboard \| Basic user, job, review and payment oversight with administrative actions and audit history. |


### 1.3 Explicitly out of scope for MVP

- Real payment processing, escrow, tax calculation, payouts or custody of funds.
- Automated background checks or identity verification vendor integration.
- Native iOS/Android applications, voice/video calling and advanced dispatch optimization.
- AI-based candidate ranking or autonomous job assignment.
- Multi-currency settlement, complex invoicing and enterprise billing.
- Production-grade dispute resolution, insurance workflows or legal contracting automation.

### 1.4 Product reference boundary

The reference marketplace publicly describes a model centered on sourcing engineers, posting jobs, filtering by attributes such as rating/experience/location, project management, communication and an engineer-side service fee. These are category-level observations, not a specification to reproduce. The MVP requirements in this document are independently defined. Reference: https://www.fieldengineer.com/


## 2. Product roles and core journeys


| Role \| Primary goals \| Key permissions |
| --- \| --- \| --- |
| Business \| Create jobs, discover engineers, review applicants, assign work, communicate, review completed work and view payment records. \| Manage own organization/jobs; view relevant engineer profiles; manage applications and assigned jobs. |
| Engineer \| Maintain profile and skills, search jobs, apply, communicate, complete assigned work and view earnings breakdown. \| Manage own profile/applications; access assigned job details; submit completion updates and eligible reviews. |
| Admin \| Moderate marketplace activity, manage accounts, inspect jobs/reviews/payments and investigate issues. \| Privileged access governed by explicit admin authorization and audit logging. |


### 2.1 Business journey

1. Register and create a business account/profile.
1. Create a job with title, description, required skills, location, schedule, budget/rate and expected deliverables.
1. Publish the job and review matching/searchable engineer profiles or incoming applications.
1. Review applicants, communicate where permitted, and assign one engineer.
1. Track job progress, confirm completion and review the engineer.
1. Inspect the sandbox payment record and fee breakdown.

### 2.2 Engineer journey

1. Register and complete a profile, including skills, experience, service area and availability.
1. Search and filter open jobs; inspect full job details.
1. Submit an application with a proposal or relevant note.
1. Receive assignment status and communicate through the job conversation.
1. Update progress and submit completion evidence or a completion request.
1. View the simulated gross amount, 10% platform fee and net amount; review the business when eligible.

### 2.3 Job lifecycle


| State \| Allowed next states (approved for MVP, M6) \| Notes |
| --- \| --- \| --- |
| DRAFT \| OPEN, CANCELLED \| Visible only to the creating business and authorized admins. |
| OPEN \| IN_REVIEW, ASSIGNED, CANCELLED, EXPIRED \| Accepts applications. |
| IN_REVIEW \| OPEN, ASSIGNED, CANCELLED \| Business is evaluating applicants. |
| ASSIGNED \| IN_PROGRESS, CANCELLED, DISPUTED \| Exactly one active assignee for MVP. |
| IN_PROGRESS \| COMPLETION_PENDING, CANCELLED, DISPUTED \| Work is underway. |
| COMPLETION_PENDING \| COMPLETED, IN_PROGRESS, DISPUTED \| Business confirms or requests further work. |
| COMPLETED \| — \| Terminal state; enables eligible review and sandbox settlement record. |
| CANCELLED / EXPIRED / DISPUTED \| — \| Terminal for MVP; admin intervention may be recorded separately. |

All state changes must be validated on the server. Store actor, timestamp, previous state, new state and optional reason in a job status history table.


## 3. Functional requirements and acceptance criteria


| ID \| Requirement \| Minimum acceptance criteria |
| --- \| --- \| --- |
| AUTH-01 \| Role-aware access \| A user cannot call endpoints or view resources outside their role and ownership/participation scope. |
| PROF-01 \| Engineer profile \| Engineer can create/update profile and skills; invalid or duplicate skill references are rejected or normalized. |
| JOB-01 \| Job posting \| Business can save draft and publish a valid job; required fields and schedule are validated. |
| JOB-02 \| Job search \| Open jobs can be filtered by skill, location, date and status; pagination and stable sorting are supported. |
| APP-01 \| Application \| An engineer can apply once per job; duplicate applications return a clear conflict response. |
| APP-02 \| Assignment \| Only the owning business can assign; concurrent assignment attempts cannot create two active assignees. |
| LIFE-01 \| Lifecycle \| Invalid transitions are rejected; each accepted transition creates an immutable history record. |
| MSG-01 \| Messaging \| Only authorized job participants and admins can read/send messages for that job. |
| REV-01 \| Review \| Review is allowed only after completion and only from an eligible participant; duplicate reviews are prevented. |
| PAY-01 \| Sandbox fee \| For a simulated gross amount G, fee = G × 0.10 and engineer net = G − fee; rounding policy is explicit. |
| NOT-01 \| Notifications \| Core events create durable notification records; failures do not roll back the business transaction. |
| ADM-01 \| Admin oversight \| Admin actions are authorized and auditable; dashboard data is paginated and access-controlled. |


### 3.1 Important business rules

- Use decimal monetary types (for example, MySQL 8 DECIMAL) rather than floating-point types.
- Define currency and rounding rules before implementing payment calculations; store fee rate and calculated amounts on each transaction record.
- Use optimistic locking or an equivalent database-safe mechanism for assignment and state changes.
- Never trust a user ID, role, price, fee or ownership claim supplied by the browser; derive identity from the authenticated principal and validate server-side.
- Use soft deletion or status changes for important marketplace records where auditability is required.

## 4. Proposed solution architecture

Recommended MVP architecture: a modular Spring Boot application (modular monolith) with clear domain boundaries, a React/TypeScript single-page application, MySQL 8 as the system of record, and asynchronous notification processing. This reduces operational complexity while keeping modules separable if scale later requires services.


| Layer \| Technology / responsibility |
| --- \| --- |
| Web client \| React + TypeScript; role-aware routes, reusable components, API client, form validation and accessible UI. |
| API and application \| Java 21 + Spring Boot 3; REST controllers, request validation, application services, authorization and exception mapping. |
| Domain \| Business rules for identity, profiles, jobs, applications, assignment, messaging, reviews, payments and notifications. |
| Persistence \| Spring Data JPA or JDBC; MySQL 8; Liquibase migrations (kept in a separate database/ folder and never applied by the application; the app runs with ddl-auto=validate); explicit transaction boundaries. |
| Async processing \| Transactional outbox or after-commit event publication for notifications; retry with bounded attempts and dead-letter/error visibility. |
| Cloud platform \| Azure App Service or Container Apps, Azure Database for MySQL 8, Azure Blob Storage if attachments are introduced, Key Vault and Application Insights. |
| Engineering workflow \| GitHub repositories, branch protection, pull requests, GitHub Actions CI and environment-based deployment. |


### 4.1 Logical component view


| Component \| Owns |
| --- \| --- |
| Identity & Access \| User accounts, roles, authentication integration, account state and authorization policy. |
| Engineer Profile \| Engineer profile, skills, experience, availability and service area. |
| Job Management \| Job creation, publication, search criteria and lifecycle state. |
| Application & Assignment \| Applications, business review, assignment rules and concurrency control. |
| Messaging \| Job-scoped threads and messages, participant checks and read state. |
| Reviews \| Eligibility, rating validation and review records. |
| Payments (sandbox) \| Simulated transaction, fee calculation, ledger-style entries and payment status. |
| Notifications \| Event-to-notification mapping, in-app inbox and email delivery adapter boundary. |
| Admin \| Moderation views, account/job actions and audit trail. |


### 4.2 Architectural guardrails

- Controllers must remain thin; business rules belong in application/domain services.
- Domains (modules) communicate through explicit service interfaces or domain events. One domain's service never uses another domain's repository.
- Avoid circular dependencies. Shared code should be limited to stable primitives such as IDs, money, clock abstractions and common API error types.
- Use DTOs at API boundaries; do not expose JPA entities directly.
- Keep external integrations behind interfaces and provide sandbox/local implementations.
- Do not introduce microservices, Kubernetes or event streaming unless a demonstrated MVP requirement justifies the operational cost.

### 4.3 Backend package layout

Backend code is organized by layer under api-services/src/main/java/com/fsm/api/:

| Package \| Contents |
| --- \| --- |
| controller \| REST controllers (thin; request validation and mapping only). |
| service \| Service interfaces and implementations holding the business rules. |
| repository \| Spring Data repositories. |
| entity \| JPA entities and the enums they use. |
| dto \| Request/response objects and commands used at API and service boundaries. |
| config \| Spring configuration (for example the Clock bean). |
| common \| Stable shared primitives: IDs, money, common API error types. |

Rules:
- Name classes by domain (Job, JobRepository, JobService, DefaultJobService, JobView) so related code is easy to find across layers.
- One domain's service never uses another domain's repository. It calls that domain's service interface or reacts to domain events.
- Never expose entities at the API boundary; map to DTOs.
- Database schema changes live only in the separate database/ folder as Liquibase changesets. The application never creates or alters tables: it runs with spring.jpa.hibernate.ddl-auto=validate and has no Liquibase dependency.


## 5. Ten-agent operating model

The following is a proposed division of work for ten Claude Code subagents. The human technical lead remains accountable for architecture, acceptance criteria, security decisions, merge approval and end-to-end correctness. Agents are contributors, not autonomous release authorities.


| ID \| Agent \| Ownership \| Primary deliverables \| Dependencies / consumers |
| --- \| --- \| --- \| --- \| --- |
| A1 \| Architecture & Orchestration \| Own architecture notes, module boundaries, API conventions, dependency map and integration plan. \| Architecture decision records (ADRs), interface contracts, integration checklist. \| All agents; resolves cross-module conflicts. |
| A2 \| Identity & Access \| Implement user/role model, authentication integration boundary, authorization policies and account lifecycle. \| Identity module, security tests, role/permission matrix. \| A3–A10 consume identity contracts. |
| A3 \| Engineer Profiles & Skills \| Implement engineer profile, skill catalog association, availability and profile search fields. \| Profile APIs, entities/migrations, validation and tests. \| A4 search; A5 job requirements; A9 admin. |
| A4 \| Jobs & Search \| Implement job CRUD, publishing, filters, pagination and lifecycle foundation. \| Job module, search APIs, job status model and tests. \| A5 applications; A7 messaging context; A9 admin. |
| A5 \| Applications & Assignment \| Implement application submission/review, assignment and concurrency-safe rules. \| Application module, assignment service, integration tests. \| A4 jobs; A3 profiles; A6 lifecycle events. |
| A6 \| Messaging & Job Lifecycle \| Implement job-scoped messaging and lifecycle history/transition rules. \| Messaging APIs, status history, event contracts and tests. \| A4/A5; A8 notifications. |
| A7 \| Reviews & Reputation \| Implement review eligibility, ratings, review moderation states and summary calculations. \| Review module, API, constraints and tests. \| A6 completion event; A9 admin. |
| A8 \| Payments & Notifications \| Implement sandbox fee calculation/records and durable notification event handling. \| Payment sandbox module, notification inbox, outbox/retry logic and tests. \| A5/A6/A7 events; A9 admin. |
| A9 \| Admin & Operations \| Implement admin dashboard APIs, moderation actions, audit views and operational visibility. \| Admin endpoints/UI, audit records, admin tests. \| All modules expose agreed admin read/action contracts. |
| A10 \| Frontend & Experience \| Implement React app shell, role-aware navigation, shared UI, API integration and end-to-end flows. \| Frontend modules, component tests, accessibility and E2E suite. \| Consumes stable API contracts from A2–A9. |


### 5.1 Shared agent instructions

- Read the root CLAUDE.md, the relevant module README and current architecture decisions before editing.
- Do not modify files owned by another agent without coordination through the technical lead.
- Do not invent endpoint shapes, enums or shared types. Use approved contracts and raise a question when they are missing.
- Create or update tests with every behavior change. Never mark work complete based only on compilation.
- Keep changes focused; document migrations, configuration changes, assumptions and known limitations.
- Do not commit secrets, production data, credentials, personal data or copied third-party code/assets.
- Report changed files, commands executed, test results, unresolved issues and handoff requirements at task completion.

### 5.2 Suggested repository ownership

Use code ownership boundaries to reduce merge conflicts. For example: backend code under api-services/src/main/java/com/fsm/api/ organized by layer (controller, service, repository, entity, dto, config) with classes named by domain (for example Job*, Application*), database changes under database/, frontend features under frontend/src/features/<feature>, shared API contracts under contracts/, and deployment assets under infra/. A1 maintains the ownership map and A10 coordinates frontend integration.


## 6. Agent execution sequence and handoffs

Sequence describes implementation dependencies, not the order in which agent instruction files are created. Agents can work in parallel only after the contracts they depend on are approved.


| Stage \| Agents \| Work and exit condition |
| --- \| --- \| --- |
| 0 — Foundation \| A1 + human lead \| Confirm MVP rules, module boundaries, repo conventions, API error format, naming, branch strategy and acceptance criteria. Exit: approved ADRs and interface skeleton. |
| 1 — Platform baseline \| A1, A2, A10 \| Create Spring Boot/React skeleton, CI, database migration baseline, auth boundary and UI shell. Exit: app starts, health checks pass, protected route/API test passes. |
| 2 — Core marketplace \| A3, A4 \| Build profile/skills and job creation/search against agreed IDs and API conventions. Exit: business can publish; engineer can maintain searchable profile. |
| 3 — Transactional workflow \| A5, A6 \| Build applications, assignment, lifecycle transitions and job-scoped messaging. Exit: one engineer can be assigned safely and participants can communicate. |
| 4 — Trust and money records \| A7, A8 \| Build eligible reviews, sandbox payment calculation/records and event-driven notifications. Exit: completed job can generate review eligibility, payment record and notifications. |
| 5 — Admin and integration \| A9 + A10 + all module agents \| Complete admin workflows, integrate frontend, resolve API mismatches and run cross-module E2E tests. Exit: all MVP journeys pass in a shared test environment. |
| 6 — Hardening and release \| A1 + all agents + human lead \| Security review, accessibility, performance smoke tests, migration rehearsal, backup/restore validation, runbook and release approval. Exit: definition of done met. |


### 6.1 Required handoff package

- Purpose and scope of the completed change.
- Files and modules changed, including database migration identifiers.
- API contract: method, path, request/response examples, status codes and authorization requirements.
- Business rules and state transitions implemented.
- Automated tests added and exact test commands/results.
- Configuration/environment variables added (names only; never secret values).
- Known gaps, risks, follow-up tasks and downstream agent dependencies.

### 6.2 Integration rules

- Merge through pull requests; no direct pushes to the protected main branch.
- Require at least one human review for shared contracts, security-sensitive code and database migrations.
- Run format/lint, unit tests, integration tests and frontend type-check/build in CI.
- Use feature flags or incomplete endpoints only when clearly marked and inaccessible to normal users.
- Resolve contract changes by updating the shared contract first, then coordinating producer and consumer changes.

## 7. Data model and domain boundaries

The following is a conceptual starting point. Exact columns, normalization and indexes should be confirmed during schema design and recorded in migrations.


| Entity \| Key relationships / purpose |
| --- \| --- |
| users \| Account identity, unique lowercase email, password hash, one role column (BUSINESS, ENGINEER or ADMIN, enforced by a CHECK constraint), account status and timestamps. See ADR 0001. |
| user_roles \| Deferred. MVP stores one role per user as a column on users (ADR 0001). Add this table only if multiple roles per user are approved; the client never supplies roles. |
| business_profiles \| Business-specific organization/contact details; owned by a business user or organization. |
| engineer_profiles \| One engineer profile per engineer account; experience, location, availability and rate fields. |
| skills / engineer_skills \| Normalized skill catalog and many-to-many engineer skill mapping. |
| jobs \| Owning business, title, description, location, schedule, budget, status, version and timestamps. |
| job_required_skills \| Required skills associated with a job. |
| job_applications \| Job, engineer, proposal, status and timestamps; unique constraint on job + engineer. |
| job_assignments \| Job, assigned engineer, assigning business, status and timestamps; enforce one active assignment per job. MySQL has no partial indexes: use a generated column plus a unique index, or a conditional update inside a transaction (design decision to confirm). |
| job_status_history \| Append-only state transitions with actor, old/new state, reason and timestamp. |
| message_threads / messages \| Job-scoped conversation and individual messages with sender and sent/read timestamps. |
| reviews \| Job, reviewer, reviewee, rating, text, moderation status; enforce eligibility and uniqueness rules. |
| sandbox_transactions / ledger_entries \| Gross amount, currency, fee rate, fee amount, engineer net, status and immutable financial breakdown. |
| notifications \| Recipient, event type, payload/reference, read state, delivery status and timestamps. |
| outbox_events \| Events committed with business data and later delivered/retried by a worker. |
| audit_logs \| Sensitive admin and business actions with actor, target, action, timestamp and correlation ID. |


### 7.1 Database integrity and concurrency

- Add foreign keys, not-null constraints, check constraints and unique constraints for core invariants.
- MySQL DDL statements commit immediately and cannot be rolled back as part of a transaction. Keep each Liquibase changeset to one logical change, include a rollback, and never edit a changeset that has already been applied.
- Use a version column for optimistic locking on jobs or assignments where concurrent updates are possible.
- Perform assignment in a database transaction; lock or conditionally update the job so two concurrent requests cannot both win.
- Persist status history and outbox events in the same transaction as the state change they describe.
- Index common filters and joins only after validating query patterns; review execution plans for search and dashboard queries.

## 8. API and integration conventions


| Concern \| Convention |
| --- \| --- |
| Base path \| /api/v1; version externally visible contracts deliberately. |
| Authentication \| Bearer token or configured secure session model; identity resolved server-side. |
| Authorization \| Role + resource ownership/participation checks at service boundary. |
| Validation \| Bean Validation on request DTOs; return field-level validation errors. |
| Errors \| Consistent problem response with code, message, correlationId and optional field errors. |
| Pagination \| Consistent page/size/sort contract; enforce maximum page size. |
| Idempotency \| Use idempotency keys for operations that may be retried, especially sandbox payment creation. |
| Dates \| Use ISO-8601 timestamps; persist UTC instants and apply user locale/time zone only for display. |
| Money \| Decimal amount plus ISO currency code; fee policy version/rate stored with each record. |
| Observability \| Propagate correlation/trace IDs across API, outbox worker and notification delivery. |


### 8.1 Illustrative endpoint groups


| Area \| Example endpoints |
| --- \| --- |
| Identity \| POST /auth/register • POST /auth/login • GET /users/me |
| Profiles \| GET/PUT /engineers/me • GET /engineers • GET /skills |
| Jobs \| POST /jobs • GET /jobs • GET /jobs/{jobId} • PATCH /jobs/{jobId} |
| Applications \| POST /jobs/{jobId}/applications • GET /jobs/{jobId}/applications • POST /applications/{id}/decision |
| Assignment \| POST /jobs/{jobId}/assignments |
| Lifecycle \| POST /jobs/{jobId}/transitions |
| Messaging \| GET/POST /jobs/{jobId}/messages |
| Reviews \| POST /jobs/{jobId}/reviews • GET /engineers/{id}/reviews |
| Sandbox payments \| POST /jobs/{jobId}/sandbox-payment • GET /payments/{id} |
| Notifications \| GET /notifications • PATCH /notifications/{id}/read |
| Admin \| GET /admin/overview • GET /admin/users • PATCH /admin/users/{id}/status |

These paths are examples for contract design, not final approved APIs. Publish OpenAPI specifications and representative payloads before parallel implementation.


## 9. Security, privacy and compliance

- Use a mature identity provider or Spring Security integration; do not create custom cryptography or roll your own token format.
- Hash locally managed passwords with a current adaptive password hashing algorithm; never store plaintext passwords.
- Enforce authorization on every protected API, including object-level ownership checks to prevent insecure direct object references.
- Store secrets in Azure Key Vault or an approved secret manager; use managed identities where possible.
- Use TLS in transit and encryption at rest; restrict database network access and application permissions.
- Validate and encode user-generated content; protect against injection, XSS, CSRF where applicable, SSRF and unsafe file uploads.
- Apply rate limits and abuse controls to login, registration, job posting, applications and messaging.
- Minimize personal data; define retention and deletion policies for accounts, messages, audit records and uploaded files.
- Keep audit trails for admin actions, account status changes, assignment overrides and payment record adjustments.
- Do not treat sandbox payments as real financial settlement; clearly label test transactions in the UI and database.

### 9.1 Security test scenarios

- Engineer A cannot read Engineer B's private profile fields or messages.
- A business cannot edit another business's job or assign an engineer to it.
- A non-admin cannot invoke admin endpoints by changing a client-side role value.
- Two simultaneous assignment requests result in exactly one active assignment.
- A user cannot submit a review for a job they did not participate in or that is not completed.
- A repeated payment request cannot create duplicate sandbox transactions.

## 10. Quality strategy and definition of done


| Test level \| Expected coverage |
| --- \| --- |
| Unit \| Domain rules, fee calculation, lifecycle transition matrix, validation and authorization policy. |
| Repository/integration \| MySQL 8 constraints, transactions, optimistic locking, outbox persistence and query behavior. |
| API \| Request validation, status codes, error contract, role/ownership enforcement and pagination. |
| Frontend \| Component behavior, forms, loading/error/empty states, role-aware navigation and accessibility. |
| End-to-end \| Business posts job → engineer applies → business assigns → parties message → job completes → review/payment/notifications. |
| Non-functional \| Security checks, performance smoke tests, accessibility checks, backup/restore and operational alerts. |


### 10.1 Definition of done

- Acceptance criteria are met and demonstrated in the shared test environment.
- Code follows module boundaries, naming conventions and agreed API contracts.
- Automated tests cover success, validation, authorization, concurrency and failure paths as appropriate.
- Database migrations are repeatable and tested against a clean database and an upgrade path.
- No secrets or sensitive production data are present in source control, logs or test fixtures.
- API documentation, README/configuration guidance and operational notes are updated.
- CI passes; pull request review comments are resolved; known limitations are documented.
- Human technical lead approves release readiness.

## 11. Azure deployment and operations


| Environment \| Purpose \| Controls |
| --- \| --- \| --- |
| Local \| Developer workflow using local MySQL 8 and mock/sandbox adapters. \| Sample env file, seeded test users, no production secrets. |
| Development \| Shared integration environment for agent work and feature validation. \| Automated deployment from approved branch; synthetic data. |
| Staging \| Release candidate validation with production-like configuration. \| Restricted access, migration rehearsal, smoke/E2E tests. |
| Production \| Live marketplace after explicit business and technical approval. \| Managed identity, Key Vault, backups, monitoring, alerts and rollback plan. |


### 11.1 Operational baseline

- Expose liveness/readiness and application health endpoints without leaking sensitive details.
- Centralize structured logs and metrics; include correlation IDs and avoid logging credentials or full sensitive message content.
- Monitor API latency/error rate, database connections, failed background jobs, outbox backlog and notification delivery failures.
- Automate MySQL 8 backups and periodically test restore procedures.
- Use backward-compatible database migrations where possible; deploy schema changes in expand/migrate/contract steps.
- Document rollback and incident triage procedures before production release.

## 12. Proposed delivery roadmap

This is an indicative eight-week plan to help sequence the work. It is a proposal, not a committed schedule. Actual duration depends on team availability, requirements decisions and integration complexity.


| Week \| Focus \| Milestone / exit |
| --- \| --- \| --- |
| 1 \| Discovery and architecture \| MVP decisions, user journeys, domain model, API conventions, repository skeleton and CI baseline approved. |
| 2 \| Identity, profiles and UI foundation \| Role-aware access foundation; engineer profile/skills; React shell and navigation. |
| 3 \| Jobs and search \| Business can create/publish jobs; engineers can search/filter and view job details. |
| 4 \| Applications and assignment \| Engineer applies; business reviews; concurrency-safe assignment works. |
| 5 \| Lifecycle and messaging \| Job state transitions/history and job-scoped messaging integrated. |
| 6 \| Reviews, sandbox payments and notifications \| Completion enables eligible reviews, fee breakdown and durable notification records. |
| 7 \| Admin, E2E and hardening \| Admin workflows; full marketplace journey passes E2E; security and accessibility issues addressed. |
| 8 \| Staging, release readiness and handover \| Deployment runbook, monitoring, backup/restore check, known-issues list and release approval. |


### 12.1 Suggested weekly review

- Demonstrate working software, not only completed tickets.
- Review acceptance criteria and test evidence for each milestone.
- Inspect cross-agent dependencies, merge conflicts and contract drift.
- Reprioritize risks and unresolved product decisions with the human lead.
- Update the architecture decision log and project status summary.

## 13. Risks, assumptions and decisions required


| Topic \| Current baseline / risk \| Decision owner / timing |
| --- \| --- \| --- |
| Authentication provider \| Decided (ADR 0001): app-issued JWT via Spring Security resource server with Nimbus, HS256, secret from FSM_JWT_SECRET, 30-minute access tokens, no refresh tokens yet. Known limitation: disabled accounts keep access until the token expires. Move to RS256 with a key store before dev/prod. \| Human lead / decided 2026-12-06 (M5) |
| Organization model \| MVP assumes a business account owns its jobs; decide whether multiple employees belong to one organization. \| Product owner / Week 1 |
| Engineer verification \| No background-check vendor in MVP; decide whether profile verification status is manually administered. \| Product owner / Week 1–2 |
| Job pricing \| Budget/rate and payment trigger need precise business rules. \| Product owner / Week 1–2 |
| Fee policy \| 10% engineer-side fee specified; currency, rounding, refunds and adjustment policy remain to be defined. \| Product owner / Week 2 |
| Completion evidence \| Define whether text confirmation, attachments or both are required. \| Product owner / Week 2 |
| Messaging delivery \| In-app inbox is MVP; decide whether email notifications are required at launch. \| Product owner / Week 3 |
| Search/location \| Define location granularity, radius behavior and whether geocoding is required. \| Product owner / Week 2 |
| Privacy/retention \| Retention, account deletion and review moderation policies require legal/business review. \| Business owner / before production |
| Azure topology \| Choose App Service vs Container Apps and networking model based on deployment constraints. \| Technical lead / Week 1–2 |


### 13.1 Working assumptions

- MVP targets a responsive web application, not native mobile apps.
- A user has one primary marketplace role in the MVP unless a product decision expands this.
- The 10% fee is calculated on the engineer-side amount in a sandbox ledger only.
- The application is initially a modular monolith deployed as one backend application.
- The human technical lead owns merges, architecture decisions and release approval.

## Appendix A. Suggested repository structure

field-service-marketplace/
├── CLAUDE.md
├── README.md
├── docs/
│   ├── architecture/
│   │   ├── adr/
│   │   ├── domain-model.md
│   │   └── api-conventions.md
│   ├── product/
│   │   ├── requirements.md
│   │   └── user-journeys.md
│   └── operations/
│       ├── deployment-runbook.md
│       └── incident-runbook.md
├── database/
│   ├── pom.xml
│   ├── liquibase.properties        (local only, gitignored, no password)
│   └── changelog/
│       ├── db.changelog-master.yaml
│       └── changes/
├── api-services/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/fsm/api/
│       │   ├── config/
│       │   ├── common/
│       │   ├── controller/
│       │   ├── service/
│       │   ├── repository/
│       │   ├── entity/
│       │   └── dto/
│       └── test/java/com/fsm/api/
├── frontend/
│   ├── package.json
│   └── src/
│       ├── app/
│       ├── components/
│       ├── features/
│       ├── services/
│       └── types/
├── contracts/
│   └── openapi/
├── infra/
│   ├── azure/
│   └── github-actions/
└── .github/
    ├── workflows/
    └── CODEOWNERS


## Appendix B. Reference and terminology

Product-category reference reviewed: FieldEngineer.com, public homepage, accessed December 5, 2026. The homepage describes a marketplace connecting businesses with engineers, job posting, engineer search/filtering, project management, communications and an engineer-side service fee. This document uses only those broad category concepts and defines an independent product and implementation.

Reference URL: https://www.fieldengineer.com/


### Glossary


| Term \| Meaning |
| --- \| --- |
| Subagent \| A specialized Claude Code agent assigned a bounded area of work with defined inputs, outputs and constraints. |
| Handoff \| A documented transfer of implementation artifacts, contracts, test evidence and open issues to another agent or the technical lead. |
| Outbox pattern \| A pattern that stores an event in the same database transaction as business data, then publishes it asynchronously with retry handling. |
| Optimistic locking \| Concurrency control using a version field to detect conflicting updates. |
| Sandbox payment \| A simulated payment record used for development/testing; it does not move real funds. |
| MVP \| Minimum viable product: the smallest coherent product release that supports the defined core user journeys. |