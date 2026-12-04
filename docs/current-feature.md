# Current Feature

The one feature in progress. Its full spec lives in `docs/features/`; the workflow is in `docs/ai-interaction.md`. `Mode:` is `learning` (developer implements, assistant reviews) or `implement` (assistant writes the code).

## Now

**F-08 Authentication, tenancy and organization provisioning** · [spec](features/F-08-auth-tenancy-provisioning.md)

Mode: implement (switched from learning on 2026-12-04, at the developer's request)
Branch: `feature/f-08-auth-tenancy`
Started: 2026-12-03

### Goal

*As a new business owner, I want to sign up and land in my own organization, so that I can start without contacting anyone.*

### Acceptance criteria

- Given a first login with a verified email, when `GET /v1/admin/me` is called, then one organization, one `ORG_ADMIN` membership and one FREE subscription are created.
- Given two parallel first calls for the same user, then exactly one organization exists afterwards.
- Given a user of organization A, when they request any resource of organization B, then the response is 404.
- Given a `VIEWER`, when they call a write endpoint, then the response is 403. Without a token, it is 401.

### Tasks

- [x] Resource server configuration (issuer, audience, clock skew)
- [x] Tenant resolver: `sub` → membership → organization
- [x] Idempotent provisioning (insert on conflict, then read)
- [x] `GET /v1/admin/me`: contract first, then implementation (user, organization, role, plan)
- [x] Role matrix with `@PreAuthorize`
- [x] ArchUnit rule: tenant repository methods take `organizationId`
- [x] Two-organization test fixture, reused by every later feature
- [ ] Commit, PR, merge (waiting for the developer)

### Decisions and notes

- Clock skew: Spring Security's default of 60 s; issuer and audience come from properties, so no custom `JwtDecoder`.
- Roles live in our `membership` table, not in Keycloak. An authorities converter maps `sub` → membership → `ROLE_<role>`; `CurrentTenant` resolves the organization the same way.
- Role hierarchy `ORG_ADMIN > OPERATOR > VIEWER`, so `hasRole('OPERATOR')` also admits admins.
- Role model revised with the developer (2026-12-04): `EDITOR` renamed to `OPERATOR` (migration `V2__rename_editor_role_to_operator.sql`, contract, `@RequireOperator`). The operator runs the screens day to day and now also owns screens and pairing (the person at the TV needs the activation code); `ORG_ADMIN` keeps account administration (organization name and time zone, plan, later users and billing). `VIEWER` stays dormant: kept in schema and backend, no viewer-specific UI work until invitations exist. Updated: overview (Target Users, section F, enums, schema note), specification, F-08, F-18, F-19 and the user stories of F-09 to F-30. "Operator" for the person running the platform is now written "platform operator".
- Provisioning uses JdbcClient with `INSERT ... ON CONFLICT (external_user_id) DO NOTHING`; the request that loses the race rolls back its own organization and reads the winner's. `email_verified` must be true (403 otherwise). Organization name derived from the email; default plan code from a property (`FREE`), not hard-coded in the logic.
- The cross-tenant 404 criterion needs a tenant resource, which arrives with the first resource feature. F-08 delivers the two-organization fixture and `CurrentTenant`, and proves that each user only sees their own organization through `/me`; the real "B's resource returns 404" test moves to the first resource feature.
- ArchUnit tenant rule covers repositories in `media`, `playlist`, `screen`: declared methods mention `OrganizationId`, and they extend `Repository<T, UUID>` instead of `JpaRepository`/`CrudRepository` (no inherited, unscoped `findById`). Passes empty until those repositories exist.
- Self-service plan selection (pricing page) is out of scope; every new organization gets the default plan.
- 401/403 are Problem Details too: `ProblemDetailsSecurityHandler` hands filter-chain errors to `ApiExceptionHandler` (new codes `UNAUTHENTICATED`, `FORBIDDEN`, `EMAIL_NOT_VERIFIED`, contract first). The advice handles `AccessDeniedException`, so a `@PreAuthorize` denial is a 403, not the catch-all 500.
- URL rules: `/v1/admin/me` any authenticated user; `/v1/admin/**` at least `VIEWER` (an endpoint without an annotation is still closed to users without an organization); everything else denied until player auth exists. Write endpoints use `@RequireOperator` / `@RequireOrgAdmin` (meta-annotations over `@PreAuthorize`, role matrix in their Javadoc).
- Keycloak: audience mapper `signage-api` on the `admin-ui` client (`infra/keycloak/signage-realm.json`). Issuer default is the local realm; `application-prod.properties` requires `KEYCLOAK_ISSUER_URI`.
- F-07 `@WebMvcTest` probe tests run without security filters (error handling only); the token-not-logged guarantee with the real chain moved to `InvalidTokenIntegrationTests`.
- Cross-tenant 404 test added to F-12's Tests (first tenant resource).
- Verified end to end on 2026-12-04 against the local Keycloak with a real signed token: no token 401, first login provisions (ORG_ADMIN, FREE), second call same organization, tampered signature 401, token without the `signage-api` audience 401, no token in the log.
- Fixed in a separate commit (pre-existing from F-07): Spring's built-in errors such as an unknown path (`NoResourceFoundException`) or an unsupported method returned Problem Details without `code`, because they reach `ApiExceptionHandler.handleExceptionInternal` without a body; the handler now builds the body first.

## Next

F-09 Admin UI shell. Features run in ID order (F-01 to F-34); see `docs/features/README.md`.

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
