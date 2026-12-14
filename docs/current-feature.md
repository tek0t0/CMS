# Current Feature

The one feature in progress. Its full spec lives in `docs/features/`; the workflow is in `docs/ai-interaction.md`. `Mode:` is `learning` (developer implements, assistant reviews) or `implement` (assistant writes the code).

## Now

_No feature in progress. Pick the next one from docs/features/README.md._

## Next

F-10 Demo deployment (its dependencies F-06 and F-09 are done). Features run in ID order (F-01 to F-34); see `docs/features/README.md`.

Carried over from F-01, before the customer pilot: autostart after a power cut on the TV (try Fully Kiosk Browser first), plus autoplay, storage quota, user agent and screensaver checks. See the F-01 Outcome.

## History

- **Project setup / restructuring** (done): monorepo layout (`api/`, `docs/`; other app folders are created when their first slice starts); backend skeleton with Spring Boot, Java 21, Maven wrapper and Actuator health (`/actuator/health`).
- **F-01 Spike: Real TV check** (done, 2026-11-25): GO for the Demo MVP; the Sony Bravia (Android TV 12) runs the player in Signital Player Browser (modern JS, service worker, images, rotation, H.264 video), but nothing autostarts after a power cut, which must be solved before the pilot. [spec](features/F-01-spike-real-tv-check.md)
- **F-02 Build tooling and platform upgrade** (done, 2026-11-25): backend renamed to `io.github.tek0t0:signage-api` and moved to Java 25 and Spring Boot 4.2.0 with virtual threads, Spotless with Palantir Java Format, unit and integration tests split between Surefire and Failsafe, and LF line endings via `.gitattributes`. [spec](features/F-02-build-tooling-and-platform-upgrade.md)
- **F-03 Spike: R2 presigned PUT** (done, 2026-11-25): GO; browser uploads with presigned PUT work on an EU-jurisdiction R2 bucket, including parallel uploads, with 10 quirks recorded for F-12 (jurisdiction in the endpoint, signed headers must be CORS-allowed, verbose R2 errors, MinIO allows all CORS origins). [spec](features/F-03-spike-r2-presigned-put.md)
- **F-04 ADR baseline** (done, 2026-11-26): `docs/adr/` with a template, ADR-001 to ADR-009 and an index, linked from the README; ADR-007 Decided (React), ADR-005 counter mechanism proposed until F-11, ADR-008 Proposed until F-21. [spec](features/F-04-adr-baseline.md)
- **F-05 Local environment and schema baseline** (done, 2026-12-02): Docker Compose stack in `infra/` (PostgreSQL, SeaweedFS with an access-rule health check, Keycloak 8180 with the `signage` realm imported from JSON, Mailpit), JPA and Flyway in `api/` with `V1__init.sql` and the FREE plan seed, `local`/`prod` profiles and Testcontainers integration tests. [spec](features/F-05-local-environment-and-schema.md)
- **F-06 CI pipeline** (done, 2026-12-02): GitHub Actions on every PR into `main` (`./mvnw verify` with Testcontainers and Spotless; Maven dependency submission plus dependency review), Dependabot and secret scanning on, repository public, ruleset "main protection" (PR plus both checks required, proven with a failing-test PR), CI badge in the README. [spec](features/F-06-ci-pipeline.md)
- **F-07 API foundation** (done, 2026-12-03): OpenAPI 3.0.3 contract skeleton with a Redocly lint job, Problem Details error handling with stable codes, contract validation of test responses, `Clock`, pagination capped at 100, request IDs, JSON logs in prod, a no-secrets-in-logs guard and Spring Modulith boundary checks. [spec](features/F-07-api-foundation.md)
- **F-08 Authentication, tenancy and organization provisioning** (done, 2026-12-04): stateless JWT resource server (Keycloak issuer, audience `signage-api`), roles from our `membership` table with `ORG_ADMIN > OPERATOR > VIEWER` (`EDITOR` renamed to `OPERATOR`, which now owns screens and pairing; `VIEWER` dormant), idempotent first-login provisioning through `GET /v1/admin/me`, 401/403 as Problem Details, `CurrentTenant`, ArchUnit tenant rule and the two-organization `TenantFixture`; the cross-tenant 404 test moved to F-12. [spec](features/F-08-auth-tenancy-provisioning.md)
- **F-09 Admin UI shell** (done, 2026-12-14): `admin-ui/` with React 19, TypeScript 5.9, Vite, Tailwind and shadcn/ui, dark by default; Keycloak login with PKCE and tokens in memory only (`oidc-client-ts`), API types generated from the contract with a typed client and TanStack Query, layout with sidebar and drawer under 1024 px and the organization, role and plan in the header, shared StatusBadge, ConfirmDialog and EmptyState with 35 Vitest tests, and the required CI job `Admin UI (check, test, build)`; oxlint replaces ESLint. [spec](features/F-09-admin-ui-shell.md)
