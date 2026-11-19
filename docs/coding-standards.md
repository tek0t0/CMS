# Coding Standards

Rules that apply to all code in this repository. App-specific commands live in each app's `CLAUDE.md`.

## General

- Keep it simple: no abstraction until a second real use case exists. Interfaces only where the overview asks for them (`MediaStorage`, billing).
- Small, focused commits. One feature slice per branch.
- No secrets in the repository. Configuration comes from environment variables (12-factor).
- English for code, comments, commit messages and docs.

## API (contract-first)

- Change `contracts/openapi.yaml` first, then the backend and the frontends.
- Paths are versioned: `/v1/admin/**` (JWT) and `/v1/player/**` (device token).
- Errors use RFC 9457 Problem Details with a stable machine-readable `code` (for example `NAME_ALREADY_EXISTS`, `QUOTA_EXCEEDED`).
- Lists are paginated with a maximum page size and a stable default sort.

## Backend (Java 21, Spring Boot)

- Package by feature under `org.sto.cmsbe`: `organization`, `media`, `playlist`, `screen`, `plan`, `player`, `security`, `storage`, `common`. No global `controller` / `service` / `repository` packages.
- Each module exposes a small public API; internals are package-private.
- Constructor injection only, no field injection.
- DTOs (Java records) at the API boundary; JPA entities never leave the service layer.
- Transactions live in the service layer.
- The tenant (organization) always comes from the verified token, never from request input. Another tenant's resource returns 404.
- Schema changes only through Flyway migrations (`V<n>__<description>.sql`). `spring.jpa.hibernate.ddl-auto` is `validate` or `none`.
- Store timestamps as UTC `Instant` / `timestamptz`.
- Never log device tokens, activation codes or other credentials.
- Health and metrics come from Spring Boot Actuator, not custom endpoints.

## Frontend (React + TypeScript)

- TypeScript `strict` mode. API types are generated from `contracts/openapi.yaml`, not written by hand.
- No imports across apps (`admin-ui` and `player-ui` are independent).
- The player stays lightweight: few dependencies, conservative browser features.

## Testing

- Every business rule in `project-overview.md` has at least one automated test.
- Unit tests: JUnit 5 + Mockito. Integration tests: Testcontainers (PostgreSQL, MinIO).
- Security tests for tenant isolation (cross-tenant access returns 404) and role enforcement.
- Test class names end in `Tests`; method names describe the behavior (`renameRejectsDuplicateName`).

## Definition of Done (per slice)

- Contract updated, backend and tests implemented, all tests green.
- Migrations added when the schema changes.
- Docs updated when behavior or decisions change (`current-feature.md`, ADRs).
