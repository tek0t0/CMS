# F-04 ADR baseline

| | |
| --- | --- |
| **Status** | Done |
| **Milestone** | M0 Walking skeleton |
| **Type** | Docs |
| **Priority** | Must |
| **Estimate** | 2 h |
| **Depends on** | none |
| **Unblocks** | F-33 |
| **Branch** | `chore/f-04-adr-baseline` |

## Goal

*As a reviewer, I want the main architecture decisions written down with their reasons, so that later changes have a baseline.*

## Decisions to record

This table is the source for the ADRs until they are written; after this feature, `docs/adr/` is the source.

| ADR | Decision | Status |
| --- | --- | --- |
| ADR-001 | Modular monolith on Java 25 and Spring Boot 4.2 (Spring MVC with virtual threads), package-private module internals, boundaries verified with Spring Modulith | Decided |
| ADR-002 | Shared-schema multi-tenancy with `organization_id`; tenant from a verified token, resolved through our `membership` table (not Keycloak Organizations) | Decided |
| ADR-003 | Keycloak for OIDC, realm exported as JSON, container memory limit, server 4 GB minimum (8 GB comfortable); managed provider as fallback | Decided |
| ADR-004 | Direct-to-storage upload with presigned PUT; S3 API (AWS SDK v2) behind `MediaStorage`; R2 in production, MinIO locally and in CI | Decided |
| ADR-005 | Plans as data with one `EntitlementService`; quota reserved with an atomic conditional `UPDATE` through JdbcClient; JdbcClient also for the item rewrite and the cleanup job | Decided (mechanism: proposed) |
| ADR-006 | Contract-first OpenAPI with generated TypeScript types and CI verification | Decided |
| ADR-007 | Player as a separate lightweight app: device token, ETag polling, local validity evaluation; React, or Preact if the TV check (F-01) shows the bundle budget is missed | Decided (framework after F-01) |
| ADR-008 | Player ETag is a hash of the playlist content only; server time comes from the HTTP `Date` header | Proposed |
| ADR-009 | Caddy as the reverse proxy with automatic HTTPS | Decided |

Background and alternatives: `docs/Roadmap/Tech stack review.md`.

## Acceptance criteria

- Given `docs/adr/`, then ADR-001 to ADR-009 exist, each with status, context, decision and consequences.
- Given the README, then it links to `docs/adr/`.

## Tasks

- [x] ADR template (status, context, decision, consequences)
- [x] ADR-001 to ADR-009, one file each (`docs/adr/ADR-001-modular-monolith.md` and so on)
- [x] Link from `README.md`

## Learning focus

Writing ADRs: stating the context and the trade-off, not just the choice.

## Open points

- ADRs are docs, so the assistant may draft them directly if you want. Resolved: the assistant drafted them, the developer reviewed them.

## Outcome

Wrote `docs/adr/` with a template, ADR-001 to ADR-009 and an index (`docs/adr/README.md`), linked from the root `README.md`. From now on `docs/adr/` is the source for these decisions, not the table above.

Decisions made during the work:

- **Template:** status, date, related, context, decision, alternatives considered, consequences (positive, negative), revisit when. A replaced ADR is marked "Superseded by ADR-xxx", never edited away.
- **ADR-007** is Decided (React): F-01 showed the TV browser handles modern JS, so the Preact fallback is not needed.
- **ADR-005** stays "Decided (counter mechanism: proposed until F-11)"; F-11's concurrency tests confirm the conditional `UPDATE`.
- **ADR-008** stays Proposed until F-21 confirms it on the TV. The content hash also covers `showWatermark` and `rotation`; CORS must expose `Date` and `ETag` if the player runs on another origin.
- **Doc fix:** the tech stack review maps the JdbcClient work as "F-11, F-27, F-15"; per the index, F-15 is the playlist items API and F-27 the upload cleanup job. The ADRs follow the index.
