# ADR-006: Contract-first OpenAPI with generated TypeScript types

| | |
| --- | --- |
| **Status** | Decided |
| **Date** | 2026-11-26 |
| **Related** | F-06 (CI), F-07 (API foundation), `docs/coding-standards.md` (API) |

## Context

Three apps share one API: the Spring Boot backend, the admin UI and the player. They live in separate folders and must not import each other's code. If the TypeScript types are written by hand, client and server drift apart silently.

The API is also part of the portfolio: reviewers should be able to read a clear, published contract. Errors need one consistent shape with stable machine-readable codes.

## Decision

- `contracts/openapi.yaml` is written by hand and is the source of truth for the API.
- Any API change starts in the contract, then the backend and the frontends, ideally in the same commit.
- TypeScript types for both UIs are generated from the contract, never written by hand.
- CI verifies that the running backend matches the contract (contract validation in F-06/F-07).
- Errors use RFC 9457 Problem Details with a stable `code` field; paths are versioned (`/v1/admin/**`, `/v1/player/**`).
- The contract is published (for example Swagger UI) for reviewers.

### Implementation (F-07, 2026-12-03)

- **OpenAPI 3.0.3**, not 3.1: the contract validator fully supports 3.0; nothing in the API needs 3.1.
- **Lint:** Redocly CLI ("recommended" rules) in the CI job `Contract (lint)`, a required check on `main`.
- **Contract validation:** `com.atlassian.oai:openapi-request-validator-mockmvc` in MockMvc tests (`openApi().isValid(...)`). Real endpoints are validated against `contracts/openapi.yaml`; F-07's test-only probes use a probe contract whose shared parts are `$ref`s into the real one.
- **Error codes:** the contract's `ErrorCode` enum is strict, so a code is added to the contract before the backend returns it; the Java `ErrorCode` enum holds only the codes the backend uses.
- **Lists:** `{ content, page }` with Spring Data's `PageMetadata` shape; page size defaults to 20 and is capped at 100 (not rejected).

### Implementation in the admin UI (F-09, 2026-12-14)

- **Types:** `openapi-typescript` generates `admin-ui/src/api/schema.d.ts` (`npm run generate:api`). The file is committed, so a contract change and its effect on the UI types land in one commit; the CI job `Admin UI (check, test, build)` (required on `main`) regenerates it and fails if it differs.
- **Client:** `openapi-fetch` calls the API with paths, parameters and bodies typed from the same file; no runtime code is generated.
- **Error codes:** UI messages are keyed by the generated `ErrorCode` (`satisfies Record<ErrorCode, string>`), so a new code in the contract fails the type check until the UI has a message for it. Unknown codes at runtime are shown as a generic error of their status.
- `openapi-typescript` 7.13 needs the TypeScript compiler API, which TypeScript 7 no longer exposes; the UIs stay on TypeScript 5.9 until it does.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Code-first (springdoc generates the spec from controllers) | Less upfront work, but the contract becomes a by-product of the implementation; API design is not reviewed on its own |
| Generate Java server stubs from the contract | Forces generated interfaces and DTO styles on the backend; harder to keep records and validation idiomatic |
| Hand-written TypeScript types | Drift between client and server is found only at runtime |
| GraphQL or gRPC | Overkill for a small CRUD API; worse fit for cache-friendly player polling with ETags |

## Consequences

**Positive**

- API design is discussed and reviewed before code.
- Frontends get compile-time errors when the contract changes.
- A readable, published contract for reviewers.

**Negative**

- The contract and the Java DTOs are maintained by hand on the server side; only the CI check keeps them aligned.
- Contract validation in CI is extra setup and must be kept fast.
- Every API change touches at least three places (contract, backend, frontend).

**Revisit when**

- Keeping Java DTOs aligned by hand becomes a frequent source of CI failures (consider generating server models).
