# F-07 API foundation

| | |
| --- | --- |
| **Status** | In progress |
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
- [ ] Request ID filter, JSON logs, masking of activation codes and tokens
- [ ] `Clock` bean, pagination helper
- [ ] Spring Modulith dependency and an `ApplicationModules.verify()` test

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
