# ADR 0001: App-issued JWT authentication

- Status: Accepted
- Date: 2026-12-06
- Milestone: M5 (JWT authentication)
- Related: `docs/architecture.md` sections 7, 8, 9, 13; `CLAUDE.md` safety rules

## Context

The spec leaves the authentication provider open (`docs/architecture.md` section 13) and requires identity, role and ownership to come from the authenticated principal (sections 3.1 and 9). The MVP has three roles (BUSINESS, ENGINEER, ADMIN) and one role per user (section 13.1). Registration is self-service for businesses and engineers. Admins are created manually.

## Decision

1. **Token type.** The application issues its own JWTs. Spring Security acts as an OAuth2 resource server and validates the tokens with Nimbus. Signing is HS256. The signing secret comes from the environment variable `FSM_JWT_SECRET` and is never stored in any file. Access tokens last 30 minutes. There are no refresh tokens yet.
2. **Known limitation.** A disabled account keeps access until its current token expires (up to 30 minutes). Revocation is out of scope for M5.
3. **Roles.** Each user has exactly one role. It is stored as a `role` column on `users`, constrained to BUSINESS, ENGINEER or ADMIN. There is no `user_roles` table for now. Registration accepts only BUSINESS or ENGINEER. ADMIN accounts are created manually later. The server never trusts a role sent by the client.
4. **Public endpoints.** `POST /api/v1/auth/register`, `POST /api/v1/auth/login` and the health endpoint. Every other endpoint requires a valid token (deny by default).
5. **Error responses.**
   - All errors use one problem body with `code`, `message`, `correlationId` and `fieldErrors`.
   - A 401 also sends `WWW-Authenticate: Bearer`.
   - A failed login returns one generic 401. It does not reveal whether the email exists.
   - A duplicate email on registration returns 409.
6. **Classes.** Following the layer packages in `CLAUDE.md`:
   - `entity/`: `UserAccount` (table `users`), `UserRole` (enum)
   - `repository/`: `UserRepository`
   - `service/`: `AuthService` (interface), `DefaultAuthService`, `JwtService`
   - `config/`: `SecurityConfig`
   - `controller/`: `AuthController`, `UserController` (`GET /api/v1/users/me`)
   - `dto/`: `RegisterRequest`, `LoginRequest`, `RegisterCommand`, `LoginCommand`, `AuthTokenView`, `UserView`
   - `common/`: the problem response type
   - No custom JWT filter. The resource server support in Spring Security handles bearer token parsing.
7. **Jobs ownership.** The `owner` column on `jobs` is deferred to the jobs controller milestone. M5 does not change the jobs table.

## Consequences

- Only one role per user. Supporting multiple roles later means adding a `user_roles` table and a migration. Section 7 keeps that option open.
- Symmetric HS256 means the same secret both signs and verifies tokens. Switching to RS256 with a key store (such as Azure Key Vault) is required before dev or prod. This is recorded in `BACKLOG.md`.
- The secret must be supplied in every environment that runs the API. A missing `FSM_JWT_SECRET` must stop the application from starting. It must not fall back to a default value.
- Account disablement is not immediate. Revocation or a short-lived token check would need a later ADR.

## Not covered by this ADR

- Password hashing algorithm, token claim names and token clock-skew tolerance. These belong to the M5 implementation and its tests.
- Refresh tokens, logout and account lockout.
- Organization model (section 13, still open).
