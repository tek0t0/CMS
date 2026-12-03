# F-07 API foundation

| | |
| --- | --- |
| **Status** | Done |
| **Milestone** | M0 Walking skeleton |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 6 h |
| **Depends on** | F-05, F-06 |
| **Unblocks** | F-08 |
| **Branch** | `feature/f-07-api-foundation` |

## Goal

*As a client developer, I want one contract and one error format, so that the admin UI and player handle every failure the same way.*

## Requirements

- **REQ-006** Other tenants' data returns 404.
- **REQ-053** Contract-first OpenAPI, verified against the backend in CI.
- **REQ-054** RFC 9457 Problem Details with stable error codes; pagination with a maximum page size.

## Business rules

- **BR-1** The 404 for "not found" and "other tenant" is identical.

## Decisions that apply

- Error codes, status codes, pagination: overview, API Overview (Conventions).
- ADR-006: contract-first; ADR-001: Spring Modulith verifies module boundaries.
- Coding standards: domain exceptions carry the code; one `@RestControllerAdvice` in `common`; injected `Clock`, never `Instant.now()`.

## Acceptance criteria

- Given invalid input, when any endpoint is called, then it returns 400 Problem Details with code `VALIDATION_FAILED` and field-level errors.
- Given a resource that does not exist or belongs to another organization, then the 404 response is identical in both cases.
- Given a list request above the maximum page size, then the size is capped at 100 and results use a stable default sort.
- Given a response from the backend, when integration tests run, then it is validated against `openapi.yaml`.

## Tasks

- [x] `contracts/openapi.yaml` skeleton: `/v1`, admin JWT and device-token security schemes, Problem schema, error code enum, pagination parameters
- [x] OpenAPI lint job in CI
- [x] Contract validation of requests and responses in integration tests
- [x] `@RestControllerAdvice` that returns Problem Details
- [x] Request ID filter, JSON logs, masking of activation codes and tokens
- [x] `Clock` bean, pagination helper
- [x] Spring Modulith dependency and an `ApplicationModules.verify()` test

## Tests

- 400 with `VALIDATION_FAILED` and field errors.
- 404 body identical for missing and foreign resources (fully proven with two organizations in F-08).
- Page size above 100 is capped; default sort is stable.
- Spring Modulith verification passes.
- An activation code or token in a request never appears in the log output.

## Learning focus

Contract-first API design, Problem Details in Spring, Spring Modulith, structured logging.

## Open points

- ~~Choose a library for contract validation in tests.~~ Resolved: `com.atlassian.oai:openapi-request-validator-mockmvc` (see `docs/current-feature.md`, decisions 1-4).
- ~~No business endpoints yet.~~ Resolved: test-only probe controller plus a probe contract that references the real `Problem` schema.

## Outcome

Done 2026-12-03 (PR #3). One contract and one error format for every client: `contracts/openapi.yaml` is linted in CI, every error is a Problem Details response with a stable `code`, responses in tests are validated against the contract, and the shared plumbing (time, pagination, request IDs, logs, module boundaries) is in place before the first business endpoint.

**What was built**

- `contracts/openapi.yaml` (OpenAPI 3.0.3): `adminJwt` and `deviceToken` security schemes, `Problem`, `FieldError`, `ErrorCode` (overview codes plus `NOT_FOUND` and `INTERNAL_ERROR`), `PageMetadata`, `page`/`size` parameters (size capped, no `maximum`), reusable 400/404/500 responses, `X-Request-Id` described. No paths yet.
- CI job `Contract (lint)` (Redocly CLI 2.86.0), the third required check on `main`.
- `common`: `ErrorCode`, `DomainException` (message = client-visible detail), `NotFoundException` (fixed text, BR-1), `ApiExceptionHandler` (domain errors, a code for every Spring MVC error, field errors without rejected values, catch-all 500 that logs and exposes nothing), `ClockConfiguration` (UTC `Clock`), `Pagination.withStableSort` (default sort plus `id`), `RequestIdFilter` (UUID per request in MDC and `X-Request-Id`).
- Configuration: Bean Validation; page size 20, max 100, `{ content, page }` format; request ID in the log pattern; request details and resolved-exception logging off; JSON logs (ECS) in `prod`.
- Tests: test-only `ProbeController` and probe contract (`$ref`s into the real contract), `ApiExceptionHandlerIntegrationTests`, `PaginationTests`, `PaginationIntegrationTests`, `LoggingIntegrationTests`, `ModularityTests`; responses validated with `openapi-request-validator-mockmvc`.

**Decisions**

- OpenAPI 3.0.3, Redocly lint, Atlassian contract validator, test-only probes (also in ADR-006).
- Simplest error handling: other 4xx map to `VALIDATION_FAILED`, the Java enum holds only codes in use, no `instance` (404 bodies are byte-identical), no parameter-level or class-level field errors yet.
- Pagination through Spring Data's web support and properties instead of custom code; the contract has no sort parameter.
- Request ID always generated by the server; no tracing library.
- "Masking" = request data is never logged, guarded by a test, instead of a log-masking layer.

**Lessons**

- Each guard was proven with a negative check: a contract mismatch, a leaked secret (`spring.mvc.log-resolved-exception=true` logs request content) and a module violation all fail the build.
- `openapi-request-validator-*` 3.0.0 is a rename of `swagger-request-validator-*`; the Java packages are unchanged and it works with Spring 7 and `MockMvcTester`.
- Spring 7 omits `type` when it is `about:blank` and sets no `instance` for `@ExceptionHandler` responses.
- Editors strip trailing spaces in `.properties` values; use ` `.
- Modulith reads compiled classes; deleted code stays in `target/` until `mvnw clean`.
- GitHub email privacy blocks pushes from the real address; the repository uses the noreply address.
- The `Dependencies` CI job is the flaky one (Maven Central 429, dependency submission HttpError); re-run the failed job.

**For later features**

- F-08: first real paths (`GET /v1/admin/me`); validate requests and responses against `contracts/openapi.yaml`; 401/403 with their own codes (Spring Security exceptions would otherwise reach the catch-all as 500); prove the identical 404 with two organizations.
- F-17: class-level validation errors for BR-2 (`validFrom` before `validUntil`) in the field error list.
- List features (F-12, F-14, F-18): prove the stable sort with database queries.
- Later: module documentation with Modulith's `Documenter`; `continue-on-error` for the dependency submission step if it keeps failing.
