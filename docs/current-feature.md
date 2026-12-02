# Current Feature

The one feature in progress. Its full spec lives in `docs/features/`; the workflow is in `docs/ai-interaction.md`. `Mode:` is `learning` (developer implements, assistant reviews) or `implement` (assistant writes the code).

## Now

**F-05 Local environment and schema baseline** · [spec](features/F-05-local-environment-and-schema.md)

Mode: learning
Branch: `feature/f-05-local-environment`
Started: 2026-11-26

### Goal

*As a developer, I want one command to start every dependency, so that each feature runs the same way locally and in CI.*

### Acceptance criteria

- Given a clean clone, when I run `docker compose up`, then PostgreSQL, SeaweedFS (bucket created, public read), Keycloak (realm imported) and Mailpit report healthy.
- Given SeaweedFS is running, when the F-03 spike page uploads a file with a presigned PUT and the file is fetched without credentials, then both succeed (ADR-010 check).
- Given a new local signup, then the verification email arrives in the Mailpit inbox and its link verifies the account.
- Given the API starts, when Flyway runs, then V1 is applied and Hibernate schema validation passes.

### Tasks

- [x] `infra/docker-compose.yaml` with health checks for PostgreSQL, SeaweedFS, Keycloak, and Mailpit (local mail catcher with a web inbox)
- [x] Keycloak realm JSON in `infra/keycloak/`: public `admin-ui` client with PKCE, self-registration on (locally and in CI; production overrides it, see F-10), email verification on, SMTP pointing at Mailpit
- [x] SeaweedFS init: bucket and anonymous read (download) access
- [x] SeaweedFS check (ADR-010): presigned PUT from the F-03 spike page, anonymous GET, path-style URLs
- [x] Add Spring Data JPA, Flyway and the PostgreSQL driver to `api/`
- [x] `V1__init.sql` from the draft, plus the FREE plan seed
- [x] Profiles `local`, `ci`, `prod`; `ddl-auto=validate`; `open-in-view=false`
- [x] Commands section for `infra/` in the root `CLAUDE.md`

### Decisions and notes

- Docker Desktop installed (2026-11-27): Docker 29.9.3, Compose v5.7.1, daemon running.
- MinIO image check (2026-11-27): `minio/minio` no longer exists on Docker Hub (API returns "object not found", `docker manifest inspect minio/minio:latest` fails); Quay's tag API needs a login and `docker manifest inspect quay.io/minio/minio:latest` fails too. Pinned `RELEASE.*` tags (2024-12 to 2025-09) are also denied on both registries. Web reports: MinIO stopped publishing community images in Oct 2025, deleted the Docker Hub repos in Sept 2026, and Quay has required authentication since 2026-09-24. So pinning a MinIO tag is not possible; a replacement S3-compatible server for local and CI is needed (decision pending, update the storage ADR).
- MinIO task scoped down (2026-11-26): no CORS rule (F-03 showed MinIO allows all origins and ignores bucket CORS, so it can't be tested locally; the real rule is set on R2 in F-10) and no path-style setting (an S3 client option, set in F-12).
- Decided (2026-11-27, ADR-010): SeaweedFS (`chrislusf/seaweedfs`, pinned tag) replaces MinIO locally and in CI. The scope-down above still applies (no CORS rule, path-style is a client option). An extra task checks presigned PUT and anonymous GET against it.
- Pinned image tags checked 2026-11-27: `postgres:18.7`, `chrislusf/seaweedfs:4.55`, `quay.io/keycloak/keycloak:26.6.4`, `axllent/mailpit:v1.34.0`.
- SeaweedFS facts from `weed help mini` (4.55): `weed mini` runs everything in one process; `-bucket=<name>` creates the bucket on startup (no init container needed); S3 on 8333 with `/healthz` and `/readyz`; `-s3.config` takes the identities file; telemetry is on by default (`-master.telemetry=false` switches it off); filer metadata lives in `/data`, so the volume must cover `/data`. The image includes `wget` and `curl`.
- SeaweedFS access tests (2026-11-30, `weed mini`, 4.55, throwaway containers):
  - Without any credentials, `mini` runs fully open (anyone can PUT and list).
  - `s3.json` with an admin identity (keys) plus `{"name": "anonymous", "actions": ["Read"]}` gives the R2-like behavior: admin key can write, anonymous GET 200 (missing key: 404 `NoSuchKey`), anonymous PUT and LIST 403, wrong key denied.
  - `s3.json` with only the anonymous identity is not enough: anonymous GET returns 403.
  - Unreliable: with `s3.json` alone (no env keys), 4 of 18 starts stayed fully open; cause not found (likely a startup race). With `AWS_ACCESS_KEY_ID`/`AWS_SECRET_ACCESS_KEY` set in the container as well, all runs were enforced, and env-only (no file) fails closed (anonymous GET 403), not open.
  - `-telemetry=false` is not a valid `mini` flag (container exits). `-master.telemetry=false` is accepted, but the startup line "Reporting anonymous cluster statistics ... once 10 GiB are stored" still appears.
  - `/readyz` returns 200 about 1 s before `-bucket` has created the bucket (requests in that gap get `NoSuchBucket`). A healthcheck on `/readyz` alone can report healthy too early; a check that an anonymous GET of a missing key returns `NoSuchKey` proves readiness, bucket and anonymous read in one go.
  - Windows PowerShell 5.1 splits dotted flags like `-master.telemetry=false` when calling `docker run` by hand (`flag provided but not defined: -master`); quote them. Not an issue inside the compose file.
  - Done (2026-11-30): bucket `signage-media` created by `-bucket`; healthcheck is an anonymous GET of `signage-media/healthcheck-probe` that must return `NoSuchKey` (tested: exit 1 for a wrong bucket, bucket present as soon as `up --wait` returns). Filer UI on `127.0.0.1:8888` kept for browsing (it bypasses S3 auth).
  - Presigned PUT probe (2026-11-30, scratch copy of the F-03 spike with endpoint `http://127.0.0.1:8333` and path-style on, region `auto` unchanged): PUT 200; public GET 200 with `image/jpeg`; `Content-Type` and `Cache-Control` kept; wrong type, wrong size and changed key all 403 (Content-Length is signed); the same URL works twice until it expires. CORS preflight from `http://localhost:8000` allows the signed headers and exposes `ETag` (SeaweedFS default `-s3.allowedOrigins=*`). Browser run done (2026-11-30): the F-03 spike now takes an optional `S3_ENDPOINT` (custom endpoint plus path-style; R2 unchanged without it); parallel uploads from the spike page, anonymous GET, wrong-file and expired-URL tests completed by the developer; bucket cleaned afterwards.
  - Approach for the setup (2026-11-30): pass the admin keys as env vars **and** in `s3.json`, and verify after each start that anonymous LIST returns 403.
  - Done (2026-12-01): the healthcheck also requires anonymous LIST to return `AccessDenied`. Verified: passes on the stack (exit 0); fails on a throwaway `weed mini` without config or keys (LIST returns `ListBucketResult`, exit 1), where the old `NoSuchKey`-only check would have passed. Comments in the compose file and `.env.example` note that the keys must match `s3.json`.
- Decided (2026-12-01): locally and in CI, Keycloak runs `start-dev` with its built-in dev database and no volume. Every `down`/`up` gives a fresh Keycloak re-imported from the realm JSON, so the JSON stays the source of truth and runs are reproducible. Accepted cost: test accounts disappear on `down`, and old `membership` rows then point to users that no longer exist (sign up again). Production uses PostgreSQL for Keycloak (F-10).
- Keycloak env vars use the Keycloak 26 names directly (`KC_BOOTSTRAP_ADMIN_USERNAME`/`_PASSWORD` in `.env`); health is checked on management port 9000 (`/health/ready`, `KC_HEALTH_ENABLED=true`) with a bash `/dev/tcp` probe, since the image has no `curl`.
- Keycloak realm done (2026-12-01): `infra/keycloak/signage-realm.json`, bind-mounted read-only at `/opt/keycloak/data/import`, `start-dev --import-realm`. Realm `signage` with registration and email verification on, SMTP `mailpit:1025` (From `noreply@signage.local`), public client `admin-ui` (Standard flow only, PKCE S256, redirect and post-logout `http://localhost:5173/*`, web origin `http://localhost:5173`; Vite's default port, revisit when the admin UI exists). No app roles in Keycloak (roles live in `membership`). Verified after `down`/`up`: import from JSON, signup → Mailpit → verified, log out and log in again with the new user.
- Decided (2026-12-02): Keycloak's host port is `8180` (`127.0.0.1:8180:8080`), so the API keeps `8080`. Admin console `http://localhost:8180/admin`, realm pages `http://localhost:8180/realms/signage/...`; the API's issuer URL will use 8180. The realm JSON holds no Keycloak URL, so it is unchanged.
- Dependencies added (2026-12-02), versions managed by Spring Boot 4.2 (no `<version>` tags): `spring-boot-starter-data-jpa`, `spring-boot-starter-flyway` (Boot 4 needs the starter; `flyway-core` alone is not auto-configured), `flyway-database-postgresql` (Flyway 10+ splits database support), `postgresql` (runtime); test: `spring-boot-testcontainers`, `testcontainers-postgresql`, `testcontainers-junit-jupiter` (Testcontainers 2.x module names).
- Decided (2026-12-02), V1 schema:
  - Byte limits use binary units: 1 MB = 1024 × 1024 bytes (FREE: 500 MB storage = 524,288,000 bytes; 10 MB image; 50 MB video). Matches the sizes Windows shows, so a file shown as "10 MB" fits a 10 MB limit. Written in SQL as `500::bigint * 1024 * 1024`.
  - The FREE plan seed has a fixed literal UUID, the same in every environment (predictable for the override runbook and tests). Code still checks entitlements, never plan IDs or codes.
  - Two indexes added to the draft, because PostgreSQL does not index FK columns: `playlist_item (media_id)` (BR-4 delete confirmation, FK check on media delete) and `screen (playlist_id)` (`ON DELETE SET NULL` on playlist delete). Other FK columns are covered by unique indexes that start with them.
  - Heads-up for the entity features: `screen.rotation` is `smallint` (map it to `short`), and watch Hibernate's validation of `String` against `text` columns.
- Decided (2026-12-02), profiles:
  - `application.properties` stays profile-free: no datasource, no `spring.profiles.active`.
  - `local`: `application-local.properties` imports `infra/.env` (`spring.config.import=optional:file:../infra/.env[.properties]`) and builds the datasource from `POSTGRES_DB`/`POSTGRES_USER`/`POSTGRES_PASSWORD`. One source of truth, no credentials in a committed file. The working directory must be `api/` (true for `mvnw` from `api/`; check the IntelliJ run configuration).
  - `local` is activated for `spring-boot:run` through the Spring Boot Maven plugin (`<profiles>`), not in `application.properties`; IntelliJ: "Active profiles" field.
  - `prod`: `application-prod.properties` holds only placeholders (`DATABASE_URL` as the full JDBC URL, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, set on the server in F-10), nothing environment-specific around them. Tested 2026-12-02: Spring Boot does **not** fail on an unresolved `${...}` in these properties; it keeps the literal text. With the whole URL as the placeholder, a missing `DATABASE_URL` still fails at startup before any connection attempt, with `'url' must start with "jdbc"`; a missing username or password shows up as a login failure for the literal `${DATABASE_USERNAME}`. F-10's runbook should name these three variables. Note: `spring-boot:run` ends with `BUILD SUCCESS` even when the app fails to start; read the app's error, not Maven's result.
  - `ci`: deferred to F-06. Tests get their database from Testcontainers via `@ServiceConnection` without a profile, so there is nothing to put in it yet.
- Lessons from the realm export (2026-12-01):
  - Configure the realm in the admin console, then use **Partial export with "groups and roles" and "clients" both on**. Without roles, the default role loses `account` → `view-profile`/`manage-account`, and the account console fails after login with "Something went wrong".
  - Check `"realm": "signage"` at the top of the export; after deleting a realm the console switches to `master`, and a master export is skipped on import (`IGNORE_EXISTING`).
  - On the Email tab, "Test connection" does not save; click Save.
  - The wizard can leave empty rows in redirect URIs and web origins; remove them.
  - Only `realm.json`-level config survives `down`/`up`; users are gone (fresh setup by design). Admin users (`master` realm) log in at `/admin`, not on the `signage` login page.
  - Opening the verification link in a browser that is already logged in shows "Something went wrong" (`RESTART_AUTHENTICATION_ERROR`, `already_logged_in`) although the email is verified. Keycloak quirk, not a config error.

## Next

F-06 CI pipeline. Features run in ID order (F-01 to F-34); see `docs/features/README.md`.

Carried over from F-01, before the customer pilot: autostart after a power cut on the TV (try Fully Kiosk Browser first), plus autoplay, storage quota, user agent and screensaver checks. See the F-01 Outcome.

## History

- **Project setup / restructuring** (done): monorepo layout (`api/`, `docs/`; other app folders are created when their first slice starts); backend skeleton with Spring Boot, Java 21, Maven wrapper and Actuator health (`/actuator/health`).
- **F-01 Spike: Real TV check** (done, 2026-11-25): GO for the Demo MVP; the Sony Bravia (Android TV 12) runs the player in Signital Player Browser (modern JS, service worker, images, rotation, H.264 video), but nothing autostarts after a power cut, which must be solved before the pilot. [spec](features/F-01-spike-real-tv-check.md)
- **F-02 Build tooling and platform upgrade** (done, 2026-11-25): backend renamed to `io.github.tek0t0:signage-api` and moved to Java 25 and Spring Boot 4.2.0 with virtual threads, Spotless with Palantir Java Format, unit and integration tests split between Surefire and Failsafe, and LF line endings via `.gitattributes`. [spec](features/F-02-build-tooling-and-platform-upgrade.md)
- **F-03 Spike: R2 presigned PUT** (done, 2026-11-25): GO; browser uploads with presigned PUT work on an EU-jurisdiction R2 bucket, including parallel uploads, with 10 quirks recorded for F-12 (jurisdiction in the endpoint, signed headers must be CORS-allowed, verbose R2 errors, MinIO allows all CORS origins). [spec](features/F-03-spike-r2-presigned-put.md)
- **F-04 ADR baseline** (done, 2026-11-26): `docs/adr/` with a template, ADR-001 to ADR-009 and an index, linked from the README; ADR-007 Decided (React), ADR-005 counter mechanism proposed until F-11, ADR-008 Proposed until F-21. [spec](features/F-04-adr-baseline.md)
