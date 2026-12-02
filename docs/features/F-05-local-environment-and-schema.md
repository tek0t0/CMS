# F-05 Local environment and schema baseline

| | |
| --- | --- |
| **Status** | In progress |
| **Milestone** | M0 Walking skeleton |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 4 h |
| **Depends on** | F-02 |
| **Unblocks** | F-06, F-07, F-08 |
| **Branch** | `feature/f-05-local-environment` |

## Goal

*As a developer, I want one command to start every dependency, so that each feature runs the same way locally and in CI.*

## Requirements

- **REQ-006** Every read and write is scoped to the caller's organization. Here: every tenant table carries `organization_id`.
- **REQ-008** Storage keys are prefixed `org/{orgId}/`. Here: the `media.storage_key` column.

## Business rules

- **BR-2** `validFrom` before `validUntil`: `CHECK` constraint on `playlist_item`.
- **BR-8** Names unique per organization, case-insensitive: unique indexes on `(organization_id, lower(name))`.

## Decisions that apply

- The schema is the SQL draft in the overview (Data Architecture). It already includes `created_by`/`updated_at`, unique dense positions, one organization per user, `screen.rotation` and `screen.last_seen_at`. Once V1 exists, the migration is the source of truth.
- FREE plan values: overview, Plan Seed Data.
- ADR-003: Keycloak realm exported as JSON and imported at startup.
- ADR-010: SeaweedFS replaces MinIO as the local and CI S3 storage (MinIO images can no longer be pulled). Pin an exact image tag.

## Acceptance criteria

- Given a clean clone, when I run `docker compose up`, then PostgreSQL, SeaweedFS (bucket created, public read), Keycloak (realm imported) and Mailpit report healthy.
- Given SeaweedFS is running, when the F-03 spike page uploads a file with a presigned PUT and the file is fetched without credentials, then both succeed (ADR-010 check).
- Given a new local signup, then the verification email arrives in the Mailpit inbox and its link verifies the account.
- Given the API starts, when Flyway runs, then V1 is applied and Hibernate schema validation passes.

## Tasks

- [x] `infra/docker-compose.yaml` with health checks for PostgreSQL, SeaweedFS, Keycloak, and Mailpit (local mail catcher with a web inbox)
- [x] Keycloak realm JSON in `infra/keycloak/`: public `admin-ui` client with PKCE, self-registration on (locally and in CI; production overrides it, see F-10), email verification on, SMTP pointing at Mailpit
- [x] SeaweedFS init: bucket and anonymous read (download) access
- [x] SeaweedFS check (ADR-010): presigned PUT from the F-03 spike page, anonymous GET, path-style URLs
- [x] Add Spring Data JPA, Flyway and the PostgreSQL driver to `api/`
- [x] `V1__init.sql` from the draft, plus the FREE plan seed
- [x] Profiles `local`, `ci`, `prod`; `ddl-auto=validate`; `open-in-view=false` (`ci` deferred to F-06: tests use Testcontainers without a profile, so it has no content yet)
- [x] Commands section for `infra/` in the root `CLAUDE.md`

## Tests

- Integration test: the context starts against a Testcontainers PostgreSQL, Flyway applies V1, schema validation passes.
- The FREE plan row exists after migration.
- BR-2 and BR-8 are only enforced by constraints here (CHECK on `playlist_item`, unique `lower(name)` indexes). Their proving tests belong to the features that write the data: BR-2 in F-17 (API validation and the database constraint), BR-8 in F-12 (media), F-14 (playlists), F-18 (screens) and F-28 (media rename).

## Learning focus

Docker Compose, Flyway, Spring profiles, Testcontainers.
