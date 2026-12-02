# F-05 Local environment and schema baseline

| | |
| --- | --- |
| **Status** | Done |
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

## Outcome

Done 2026-12-02. One command (`docker compose up -d --wait` in `infra/`) starts every dependency; the API migrates its schema with Flyway and runs against it locally and in tests.

**What was built**

- `infra/docker-compose.yaml` with pinned images (`postgres:18.7`, `chrislusf/seaweedfs:4.55`, `quay.io/keycloak/keycloak:26.6.4`, `axllent/mailpit:v1.34.0`), ports bound to `127.0.0.1`, required variables from `infra/.env` (template `.env.example`), and a health check per service.
- SeaweedFS (`weed mini`) replaces MinIO (ADR-010): bucket `signage-media`, admin identity plus anonymous read in `infra/seaweedfs/s3.json`. The health check proves the bucket, anonymous read **and** that anonymous LIST is denied, so a gateway that started without access rules is reported unhealthy. Presigned PUT and anonymous GET verified from the F-03 spike page.
- Keycloak on host port 8180 (the API keeps 8080), `start-dev --import-realm` with `infra/keycloak/signage-realm.json`: realm `signage`, registration and email verification on, SMTP to Mailpit, public client `admin-ui` (Standard flow, PKCE S256, `http://localhost:5173`). Signup → Mailpit → verified → login proven after a fresh `down`/`up`.
- `api/`: Spring Data JPA, Flyway (Boot 4 starter plus `flyway-database-postgresql`), PostgreSQL driver; `ddl-auto=validate`, `open-in-view=false`.
- `V1__init.sql`: the schema draft plus two FK indexes and the FREE plan seed.
- Profiles: `local` (imports `infra/.env`, activated for `spring-boot:run` by the Maven plugin) and `prod` (datasource only from `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`). `ci` deferred to F-06.
- Tests: `TestcontainersConfiguration` (`@ServiceConnection` PostgreSQL, shared by all integration tests); `SchemaMigrationIntegrationTests` (Flyway at version 1, FREE plan limits).
- Commands, URLs and rules in the root `CLAUDE.md` (section "Local Environment").

**Decisions**

- Keycloak locally and in CI: built-in dev database, no volume; every `down`/`up` re-imports the realm and wipes users. Production uses PostgreSQL (F-10).
- Byte limits in binary units (1 MB = 1024 × 1024 bytes); FREE plan seed with a fixed UUID.
- Local credentials have one source of truth (`infra/.env`); prod values only from the server environment.
- BR-2 and BR-8 are enforced by constraints here; their proving tests are in F-12, F-14, F-17, F-18 and F-28.

**Lessons**

- Realm export: Partial export with "groups and roles" and "clients" on (without roles the account console breaks after login), check `"realm": "signage"`, Save on the Email tab.
- Spring Boot keeps an unresolved `${...}` in datasource properties as literal text; a missing `DATABASE_URL` fails with `'url' must start with "jdbc"`. `spring-boot:run` reports `BUILD SUCCESS` even when the app fails to start.
- Boot 4 needs `spring-boot-starter-flyway` (not just `flyway-core`); Testcontainers 2.x uses `testcontainers-*` module names and `org.testcontainers.postgresql.PostgreSQLContainer`.

**For later features**

- F-06: decide whether a `ci` profile is needed.
- F-07 onward: map `screen.rotation` (`smallint`) to `short`; check Hibernate validation of `String` against `text` columns.
- F-08/F-10: the token issuer is `http://localhost:8180/realms/signage` locally; when the API runs inside Docker, set a fixed Keycloak hostname (`KC_HOSTNAME`). Revisit the `admin-ui` redirect URIs when the admin UI exists.
- F-10: name the three `DATABASE_*` variables in the server runbook; Keycloak on PostgreSQL; turn off self-registration in production.
