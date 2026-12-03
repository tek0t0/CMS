# Current Feature

The one feature in progress. Its full spec lives in `docs/features/`; the workflow is in `docs/ai-interaction.md`. `Mode:` is `learning` (developer implements, assistant reviews) or `implement` (assistant writes the code).

## Now

**F-07 API foundation** · [spec](features/F-07-api-foundation.md)

Mode: learning
Branch: `feature/f-07-api-foundation`
Started: 2026-12-02

### Goal

*As a client developer, I want one contract and one error format, so that the admin UI and player handle every failure the same way.*

### Acceptance criteria

- Given invalid input, when any endpoint is called, then it returns 400 Problem Details with code `VALIDATION_FAILED` and field-level errors.
- Given a resource that does not exist or belongs to another organization, then the 404 response is identical in both cases.
- Given a list request above the maximum page size, then the size is capped at 100 and results use a stable default sort.
- Given a response from the backend, when integration tests run, then it is validated against `openapi.yaml`.

### Tasks

- [x] `contracts/openapi.yaml` skeleton: `/v1`, admin JWT and device-token security schemes, Problem schema, error code enum, pagination parameters
- [x] OpenAPI lint job in CI
- [x] Contract validation of requests and responses in integration tests
- [x] `@RestControllerAdvice` that returns Problem Details
- [x] Request ID filter, JSON logs, masking of activation codes and tokens
- [x] `Clock` bean, pagination helper
- [x] Spring Modulith dependency and an `ApplicationModules.verify()` test

### Decisions and notes

- Task order (2026-12-02), contract first (ADR-006): 1 `openapi.yaml` skeleton, 2 lint job, 3 Problem Details advice and error codes, 4 contract validation in tests, 5 `Clock` and pagination, 6 request ID, JSON logs, masking, 7 Spring Modulith.
- Decided (2026-12-02):
  1. **OpenAPI 3.0.3**, not 3.1: the contract validator fully supports 3.0, its 3.1 support is less proven, and the API needs no 3.1 feature. Moving to 3.1 later is a small change.
  2. **Lint with Redocly CLI** (`npx @redocly/cli lint`, 2.86.0 at the time), "recommended" ruleset, no `package.json` needed. Can also render the contract as HTML for reviewers later.
  3. **Contract validation with `com.atlassian.oai:openapi-request-validator-mockmvc` 3.0.0** (May 2026): validates MockMvc requests and responses against the contract (`openApi().isValid(spec)`). The library was renamed in 3.0.0; the old `swagger-request-validator-mockmvc` is only a relocation. Spring 7 compatibility not confirmed from the POM; fallback: validate response bodies against the Problem schema with a JSON Schema validator.
  4. **Proof without business endpoints:** a test-only controller in `src/test/java` (validated body → 400, not found → 404, paginated list → cap and sort) and a test contract `src/test/resources/openapi-probe.yaml` whose probe paths `$ref` the real `Problem` schema in `contracts/openapi.yaml`. Real paths are validated against the main contract from F-08 (`GET /v1/admin/me`) on.
- Contract skeleton done (2026-12-02), `contracts/openapi.yaml`:
  - `paths: {}`; `/v1` goes into each path (`/v1/admin/...`, `/v1/player/...`), not into the server URL. Server is relative (`/`); Redocly warns about `localhost` server URLs (`no-server-example.com`).
  - Security schemes `adminJwt` (bearer JWT) and `deviceToken` (bearer, opaque); no global `security`, each operation declares its own.
  - `ErrorCode` enum: the overview's initial codes plus `NOT_FOUND` (every Problem carries a code, including 404) and `INTERNAL_ERROR` (catch-all 500, no internal details). The enum is strict in 3.0, so a new code must be in the contract before the backend returns it; clients handle unknown codes gracefully.
  - `Problem` (required `title`, `status`, `code`; optional `type`, `detail`, `instance`, `errors`), `FieldError` (`field`, `message`; never the rejected value).
  - `PageMetadata` (`size`, `number`, `totalElements`, `totalPages`): list responses are `{ content, page }`, Spring Data's `VIA_DTO` format, so no mapping code. `PageSize` has **no `maximum`**: sizes above 100 are capped, not rejected (a `maximum` would make the cap test invalid by contract).
  - Reusable responses `ValidationFailed` (400), `NotFound` (404), `InternalError` (500), all `application/problem+json`.
  - Lint: `docker run --rm -v <repo>/contracts:/spec redocly/cli:2.86.0 lint /spec/openapi.yaml` (no Node.js on this machine). 0 errors; 8 expected `no-unused-components` warnings until F-08 adds paths.
- Lint job done (2026-12-02, PR #3): job `Contract (lint)` in `ci.yml` runs `npx --yes @redocly/cli@2.86.0 lint contracts/openapi.yaml --format=github-actions` (Node.js is preinstalled on the runner; errors fail, warnings are annotations only). Added as the third required check in the ruleset "main protection" (the rules API replaces the whole rule list, so all four rules are sent again).
- Push blocked (2026-12-02): GitHub email privacy now rejects pushes from the real address (GH007). This repository's `user.email` is set to the noreply address `56514814+tek0t0@users.noreply.github.com`; the two unpushed commits were re-authored before the push. Set it with `--global` to cover other repositories.
- Decided (2026-12-03), step 3 error handling, the simplest variant of each choice:
  1. No extra error code for 405/406/415: every 4xx except 404 maps to `VALIDATION_FAILED` (only client programming errors hit those statuses). No contract change.
  2. The Java `ErrorCode` enum holds only codes the backend returns now (`VALIDATION_FAILED`, `NOT_FOUND`, `INTERNAL_ERROR`); later features add theirs with their status.
  3. `instance` is left to Spring. Tested (2026-12-03): for responses from our `@ExceptionHandler` methods Spring sets **no** `instance`, and it omits `type` when it is the default `about:blank`. The 404 body is `{"detail":"The requested resource was not found.","status":404,"title":"Not Found","code":"NOT_FOUND"}`, so 404 bodies for "missing" and "foreign" are byte-identical, and the test compares the whole body.
  - Kept out for now: handling `HandlerMethodValidationException` with field errors (no constrained request parameters exist yet; it still returns 400 `VALIDATION_FAILED`), class-level ("global") validation errors (F-17 adds them for BR-2), sorting of field errors.
- Contract validation done (2026-12-03), step 4:
  - Dependency `com.atlassian.oai:openapi-request-validator-mockmvc` 3.0.0 (test scope, version in the `openapi-request-validator.version` property; not managed by Spring Boot). Despite the artifact rename, the Java packages are unchanged (`com.atlassian.oai.validator...`). Works with Spring 7: `openApi().isValid(validator)` returns a `ResultMatcher`, and `MockMvcTester` takes it via `assertThat(result).matches(...)`.
  - `api/src/test/resources/openapi-probe.yaml` describes the probe endpoints; its 400/404/500 responses are `$ref`s to `../../../../contracts/openapi.yaml#/components/responses/...`. The validator loads it as a **file** (`Path.of("src/test/resources/openapi-probe.yaml")`, tests run in `api/`), so the relative refs resolve from the source location; loaded from the classpath (`target/test-classes`) the relative path would be one level off.
  - Request validation is set to `IGNORE` for the probe contract (`LevelResolver`, key `validation.request`): the probes send invalid requests on purpose. Real endpoints (F-08 on) validate requests and responses against `contracts/openapi.yaml`.
  - Every test in `ApiExceptionHandlerIntegrationTests` ends with `assertThat(result).matches(openApi().isValid(CONTRACT))`.
  - Negative check: adding a required property to the real `Problem` schema made all 5 tests fail (`validation.response.body.schema.required`), so the refs resolve and a backend/contract mismatch breaks the build. Contract restored afterwards.
- `Clock` and pagination done (2026-12-03), step 5:
  - `common/ClockConfiguration`: `Clock` bean = `Clock.systemUTC()`. Code injects `Clock` and uses `Instant.now(clock)`; tests replace the bean with a fixed clock.
  - Pagination through Spring Data's web support, configured in `application.properties`: `spring.data.web.pageable.default-page-size=20`, `max-page-size=100` (larger sizes are capped silently, matching the contract), `serialization-mode=via-dto` (a returned `Page` is written as `{ content, page: { size, number, totalElements, totalPages } }`, exactly the contract's `PageMetadata`, no mapping code). Controllers take a `Pageable` parameter and return `Page<T>`.
  - `common/Pagination.withStableSort(pageable, defaultSort)`: keeps page number and size, applies the endpoint's default sort plus `id` as tie-breaker, ignores any client sort (the contract has no sort parameter).
  - Tests: `PaginationTests` (unit: tie-breaker, page and size kept, client sort ignored); `PaginationIntegrationTests` (`size=500` gives `page.size` 100, default 20, list shape `{content, page}`), each response validated against the probe contract (`/probe/page` references the real `PageNumber`, `PageSize` and `PageMetadata`; the probe response schema has `additionalProperties: false`, so Spring's old direct `PageImpl` format would fail). The probe validator moved into a shared test helper, `ProbeContract.VALIDATOR`.
  - "Stable default sort" on real data is proven with database queries in the list features (F-12, F-14, F-18).
- Request ID, JSON logs and masking done (2026-12-03), step 6:
  - `common/RequestIdFilter` (`OncePerRequestFilter`, highest precedence): a fresh UUID per request in the MDC (`requestId`) and in the `X-Request-Id` response header. An incoming `X-Request-Id` is ignored (simplest, and clients cannot inject text into the logs). No tracing library (Micrometer Tracing) for now. The contract's description mentions the header.
  - Plain-text logs locally and in tests show the ID via `logging.pattern.correlation=[%X{requestId:-}] `. The ` ` is a deliberate escaped space: a plain trailing space is stripped by editors on save (that happened during the work), and the ID then sticks to the logger name.
  - JSON logs in production only: `logging.structured.format.console=ecs` in `application-prod.properties` (Elastic Common Schema, one JSON object per line; MDC values become fields). Checked by running the app locally with the setting: `{"@timestamp":...,"log":{"level":"INFO",...},"service":{"name":"signage-api"},"message":"Started SignageApplication ...","ecs":{"version":"8.11"}}`.
  - Masking approach: **request data is never logged**, instead of a regex masking layer in the log output (fragile, easy to bypass). `spring.mvc.log-request-details=false` and `spring.mvc.log-resolved-exception=false` set explicitly; the catch-all logs only method and path (`getRequestURI()`, no query string); exception messages of our own code must not contain credentials (`DomainException` Javadoc).
  - `LoggingIntegrationTests` (`OutputCaptureExtension`): fresh UUID per response, incoming ID ignored, the 500 log line carries the request ID, and secrets sent in the `Authorization` header, the query string, broken JSON, a wrong field type and an invalid body never appear in the output. Negative check: with `-Dspring.mvc.log-resolved-exception=true` the secret test fails, because Spring then logs `Resolved [HttpMessageNotReadableException: JSON parse error: ... "SECRET-WRONG-TYPE" ...]`.
- Spring Modulith done (2026-12-03), step 7:
  - `spring-modulith-bom` 2.2.0 imported in `<dependencyManagement>` (version in the `spring-modulith.version` property; not managed by Spring Boot; 2.2.0 is built against Spring Boot 4.2.0 and brings ArchUnit 1.5.1), plus `spring-modulith-starter-test` (test scope).
  - `ModularityTests` (unit test, Surefire, about 3 s, no Spring context): `ApplicationModules.of(SignageApplication.class).verify()`. Each direct sub-package of `io.github.tek0t0.signage` is a module; types in a module's base package are its API, sub-packages are internal; no cycles. Today the only module is `common`.
  - Negative check: two throwaway modules where one used a class from the other's `internal` sub-package failed with "Module 'zzalpha' depends on non-exposed type ... within module 'zzbeta'". Removed afterwards. Trap: the check reads compiled classes, so deleted classes stay in `target/` until `mvnw clean`.
  - With our flat packages, a module's internals are package-private (repositories, entities), and Modulith adds the cycle check and the "no use of another module's internals" rule. Generating module documentation (`Documenter`) is not set up yet.
- Flaky CI again (2026-12-03): the `Dependencies` job failed with `Failed to submit snapshot: HttpError` (GitHub's dependency submission API rejected the upload without details; no dependency had changed). `gh run rerun <id> --failed` turned it green. Together with the Maven Central 429 from F-06, this job is the flaky one; if it keeps happening, consider making the submission step `continue-on-error` and keeping only the review as the blocking part.
- No AI attribution anywhere (2026-12-02): the rule in `docs/ai-interaction.md` now covers pull requests and comments too; the line was removed from PR #1's description.

## Next

F-08 Authentication, tenancy and organization provisioning. Features run in ID order (F-01 to F-34); see `docs/features/README.md`.

Carried over from F-01, before the customer pilot: autostart after a power cut on the TV (try Fully Kiosk Browser first), plus autoplay, storage quota, user agent and screensaver checks. See the F-01 Outcome.

## History

- **Project setup / restructuring** (done): monorepo layout (`api/`, `docs/`; other app folders are created when their first slice starts); backend skeleton with Spring Boot, Java 21, Maven wrapper and Actuator health (`/actuator/health`).
- **F-01 Spike: Real TV check** (done, 2026-11-25): GO for the Demo MVP; the Sony Bravia (Android TV 12) runs the player in Signital Player Browser (modern JS, service worker, images, rotation, H.264 video), but nothing autostarts after a power cut, which must be solved before the pilot. [spec](features/F-01-spike-real-tv-check.md)
- **F-02 Build tooling and platform upgrade** (done, 2026-11-25): backend renamed to `io.github.tek0t0:signage-api` and moved to Java 25 and Spring Boot 4.2.0 with virtual threads, Spotless with Palantir Java Format, unit and integration tests split between Surefire and Failsafe, and LF line endings via `.gitattributes`. [spec](features/F-02-build-tooling-and-platform-upgrade.md)
- **F-03 Spike: R2 presigned PUT** (done, 2026-11-25): GO; browser uploads with presigned PUT work on an EU-jurisdiction R2 bucket, including parallel uploads, with 10 quirks recorded for F-12 (jurisdiction in the endpoint, signed headers must be CORS-allowed, verbose R2 errors, MinIO allows all CORS origins). [spec](features/F-03-spike-r2-presigned-put.md)
- **F-04 ADR baseline** (done, 2026-11-26): `docs/adr/` with a template, ADR-001 to ADR-009 and an index, linked from the README; ADR-007 Decided (React), ADR-005 counter mechanism proposed until F-11, ADR-008 Proposed until F-21. [spec](features/F-04-adr-baseline.md)
- **F-05 Local environment and schema baseline** (done, 2026-12-02): Docker Compose stack in `infra/` (PostgreSQL, SeaweedFS with an access-rule health check, Keycloak 8180 with the `signage` realm imported from JSON, Mailpit), JPA and Flyway in `api/` with `V1__init.sql` and the FREE plan seed, `local`/`prod` profiles and Testcontainers integration tests. [spec](features/F-05-local-environment-and-schema.md)
- **F-06 CI pipeline** (done, 2026-12-02): GitHub Actions on every PR into `main` (`./mvnw verify` with Testcontainers and Spotless; Maven dependency submission plus dependency review), Dependabot and secret scanning on, repository public, ruleset "main protection" (PR plus both checks required, proven with a failing-test PR), CI badge in the README. [spec](features/F-06-ci-pipeline.md)
