# F-03 Local environment and schema baseline

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M0 Walking skeleton |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 4 h |
| **Depends on** | F-01 |
| **Unblocks** | F-04, F-05, F-06 |
| **Branch** | `feature/f-03-local-environment` |

## Goal

*As a developer, I want one command to start every dependency, so that each feature runs the same way locally and in CI.*

## Requirements

- **REQ-006** Every read and write is scoped to the caller's organization. Here: every tenant table carries `organization_id`.
- **REQ-008** Storage keys are prefixed `org/{orgId}/`. Here: the `media.storage_key` column.

## Business rules

- **BR-2** `validFrom` before `validUntil`: `CHECK` constraint on `playlist_item`.
- **BR-8** Names unique per organization, case-insensitive: unique indexes on `(organization_id, lower(name))`.

## Decisions that apply

- The schema is the SQL draft in the overview (Data Architecture). It already includes `created_by`/`updated_at`, unique dense positions and one organization per user. Once V1 exists, the migration is the source of truth.
- FREE plan values: overview, Plan Seed Data.
- ADR-003: Keycloak realm exported as JSON and imported at startup.

## Acceptance criteria

- Given a clean clone, when I run `docker compose up`, then PostgreSQL, MinIO (bucket and CORS set) and Keycloak (realm imported) report healthy.
- Given the API starts, when Flyway runs, then V1 is applied and Hibernate schema validation passes.

## Tasks

- [ ] `infra/docker-compose.yml` with health checks for PostgreSQL, MinIO, Keycloak
- [ ] Keycloak realm JSON in `infra/keycloak/`: public `admin-ui` client with PKCE, self-registration, email verification on
- [ ] MinIO init: bucket, CORS rule for PUT from the admin origin, path-style access
- [ ] Add Spring Data JPA, Flyway and the PostgreSQL driver to `api/`
- [ ] `V1__init.sql` from the draft, plus the FREE plan seed
- [ ] Profiles `local`, `ci`, `prod`; `ddl-auto=validate`; `open-in-view=false`
- [ ] Commands section for `infra/` in the root `CLAUDE.md`

## Tests

- Integration test: the context starts against a Testcontainers PostgreSQL, Flyway applies V1, schema validation passes.
- The FREE plan row exists after migration.

## Learning focus

Docker Compose, Flyway, Spring profiles, Testcontainers.
