# Digital Signage CMS — Development Plan

Nov 20, 2026 · @Stoyan Mitev

## Executive summary

The goal is a working, production-ready multi-tenant MVP, built end to end as hands-on practice in Java 25, Spring Boot 4, PostgreSQL, CI/CD and the full development cycle. There is no hard deadline: quality and understanding come before speed, and the dates in this plan are pacing targets, not commitments. The plan has 6 milestones, 7 epics and 24 features covering 58 requirements and all 14 business rules.

**Scope stays whole.** The full MVP is estimated at about 165 hours, roughly 7 weeks at 25 hours a week. With no fixed date, nothing is cut: the Should-have features stay in the MVP. If a milestone takes longer, the target dates move and the Definition of Done stays the same. Each milestone also has a learning focus (see Roadmap), so every stage practises a specific part of the stack.

**How we deliver**

- **Walking skeleton first.** Week 1 ends with login, organization provisioning, one API call, CI and a deployed demo environment. Nothing else gets built on an undeployed base.
- **Vertical slices.** Each feature ships end to end: OpenAPI contract, migration, service, controller, admin UI and tests together, not one layer per week.
- **Risk first.** Two one-hour spikes run in week 1: the real-TV browser check and a presigned PUT smoke test against real R2. Both can change the plan if they fail.
- **Contract first.** The OpenAPI file for a slice is written and reviewed before its controller.
- **Two release gates.** *Demo MVP* (end of M5) is a live product with the friend's bar as the first tenant. *Public launch* (after the MVP) adds what open signup needs: single-use activation codes, account and data deletion, legal pages and abuse monitoring. Keeping them apart stops launch hardening from eating MVP time.

**Decisions needed this week** (details in Open questions): the real TV models and browser check, the hosting provider, and how the tenant is resolved from the token. The plan recommends a default for each, so work can start on Monday either way.

## Requirements inventory

The two spec files give 58 requirements: 45 Must, 8 Should, 5 Could. Each one maps to a feature, so nothing in the spec is dropped quietly. Priorities use MoSCoW (Must, Should, Could, Won't) and apply to the Demo MVP. Items marked *inferred* are not in the spec but follow from it.

| ID | Area | Requirement | Priority | Feature |
| --- | --- | --- | --- | --- |
| REQ-001 | Auth | Self-service signup with the Free plan | Must | F-04 |
| REQ-002 | Auth | Organization created automatically and idempotently on first login | Must | F-04 |
| REQ-003 | Auth | OIDC login with Authorization Code + PKCE in the admin UI | Must | F-05 |
| REQ-004 | Auth | Backend is a stateless JWT resource server | Must | F-04 |
| REQ-005 | Auth | Roles ORG\_ADMIN, EDITOR, VIEWER enforced with method-level security | Must | F-04 |
| REQ-006 | Tenancy | Every read and write scoped to the caller's organization; other tenants' data returns 404 | Must | F-03, F-04 |
| REQ-007 | Tenancy | Tenant taken only from the verified token, never from request input | Must | F-04 |
| REQ-008 | Tenancy | Storage keys prefixed `org/{orgId}/` | Must | F-08 |
| REQ-009 | Plans | Plans, subscriptions and entitlement overrides stored as data | Must | F-07 |
| REQ-010 | Plans | One EntitlementService; code checks entitlements, never plan names | Must | F-07 |
| REQ-011 | Plans | Quotas for screens, total storage, max image size, max video size | Must | F-07 |
| REQ-012 | Plans | Atomic quota counters; parallel uploads cannot exceed limits | Must | F-07 |
| REQ-013 | Plans | Manual per-organization overrides (for example 12 screens for the bar) | Must | F-07 |
| REQ-014 | Plans | Downgrade or non-payment never switches content off; only blocks new screens or uploads | Must | F-07 |
| REQ-015 | Plans | Archived media still counts toward storage | Must | F-07, F-09 |
| REQ-016 | Media | Upload JPEG and PNG, validated by file signature | Must | F-08 |
| REQ-017 | Media | Direct-to-storage upload: initiate, presigned PUT, finalize | Must | F-08 |
| REQ-018 | Media | Multi-file upload with per-file progress, retry and a small concurrency limit | Must | F-08 |
| REQ-019 | Media | Idempotent finalize; size, magic bytes and dimensions checked | Must | F-08 |
| REQ-020 | Media | Public URL returned only when media is READY | Must | F-08 |
| REQ-021 | Media | Editable display name, unique per organization (case-insensitive); original filename kept | Must | F-09 |
| REQ-022 | Media | Archive and restore; archived media greyed out in playlists, skipped by the player | Must | F-09 |
| REQ-023 | Media | Delete with confirmation listing affected playlists; removes their items | Must | F-09 |
| REQ-024 | Media | Replace file keeping Media ID and playlist references; new storage key | Should | F-10 |
| REQ-025 | Media | Cleanup job marks expired PENDING uploads ABANDONED, frees quota, retries failed deletes | Should | F-11 |
| REQ-026 | Media | Preview uses the original file | Must | F-09 |
| REQ-027 | Media | Video upload (MP4, H.264 + AAC) | Won't (post-MVP) | Backlog |
| REQ-028 | Playlists | Unique name per organization, mandatory orientation | Must | F-12 |
| REQ-029 | Playlists | Ordered items; empty playlist is valid; same media may repeat | Must | F-13 |
| REQ-030 | Playlists | Per-item display duration | Must | F-13 |
| REQ-031 | Playlists | Reorder by sending the full ordered list plus version; 409 on stale version | Must | F-13 |
| REQ-032 | Playlists | Edits take effect immediately after saving | Must | F-13 |
| REQ-033 | Playlists | Orientation mismatch (media vs playlist) warns, never blocks | Must | F-13 |
| REQ-034 | Playlists | Duplicate playlist action | Could | F-12 |
| REQ-035 | Validity | Optional validFrom (inclusive) and validUntil (exclusive), stored as UTC | Must | F-14 |
| REQ-036 | Validity | Date-only input defaults to start and end of day in the organization time zone | Must | F-14 |
| REQ-037 | Validity | Expired is computed, never stored; expired items greyed out and suggested for cleanup | Must | F-14 |
| REQ-038 | Screens | Unique name, mandatory orientation, immutable ID | Must | F-15 |
| REQ-039 | Screens | 6-character globally unique activation code without look-alike characters | Must | F-15 |
| REQ-040 | Screens | At most one playlist per screen; many screens may share one | Must | F-16 |
| REQ-041 | Screens | Multi-select assignment of one playlist to many screens | Must | F-16 |
| REQ-042 | Screens | Pairing status shown; regenerating the code revokes the device token | Must | F-15, F-17 |
| REQ-043 | Screens | Screen count limited by plan; deleting a screen frees the slot and revokes its token | Must | F-15 |
| REQ-044 | Player | Pairing by short URL and code; long-lived device token stored in the browser | Must | F-17, F-18 |
| REQ-045 | Player | Playlist polling with ETag; 304 when unchanged; server time in response | Must | F-18 |
| REQ-046 | Player | Clock offset from server time; validity evaluated locally | Must | F-19 |
| REQ-047 | Player | Fit/contain rendering with letterboxing | Must | F-19 |
| REQ-048 | Player | Dark, low-brightness fallback when nothing is playable | Must | F-19 |
| REQ-049 | Player | Watermark drawn by the player when the plan requires it | Must | F-19 |
| REQ-050 | Player | Offline caching with a service worker | Must | F-20 |
| REQ-051 | Player | Small bundle, conservative browser features, nightly self-reload | Must | F-20 |
| REQ-052 | Player | Pairing screen usable with a TV remote, readable from a distance | Must | F-18 |
| REQ-053 | API | Contract-first OpenAPI, verified against the backend in CI; TS types generated | Must | F-03 |
| REQ-054 | API | RFC 9457 Problem Details with stable error codes; pagination with max page size | Must | F-03 |
| REQ-055 | Security | Rate limits on pairing, signup and upload initiation; codes and tokens never logged | Must | F-21 |
| REQ-056 | Security | Secure headers, CORS limited to admin origin, dependency and image scanning | Should | F-21 |
| REQ-057 | Ops | Health checks, structured logs with request ID, basic metrics, automated backups | Should | F-22 |
| REQ-058 | UX | Dark mode by default; confirm destructive actions; clear status badges | Must | F-05, all UI |

Spec items kept for the **Public launch** gate, not the Demo MVP: single-use activation codes with expiry, account and data deletion (GDPR), terms of use and takedown process, idle Free account cleanup, CAPTCHA tuning, audit log for subscription and role changes.

## Open questions and decisions

Four questions block week 1 and need an answer by 27 Nov: the TV check, hosting, tenant resolution and the validUntil default. Each one has a recommended default, so work never waits. Questions that don't block the MVP (product name, prices, billing provider, VAT) are listed at the end.

**Status (23 Nov 2026):** the recommended defaults for Q3 to Q14 are accepted and written into `project-overview.md`, `project-specifications.md` and `coding-standards.md`. Q2 is decided for server size only; the provider is still open. Q1 stays open until spike S-1.

| # | Question | Why it matters | Recommended default | Blocks | Decide by |
| --- | --- | --- | --- | --- | --- |
| Q1 | Real TV check: models, does the built-in browser open normal sites, Wi-Fi or Ethernet? | Decides whether the player runs on the TVs or needs a stick, mini PC or Raspberry Pi | Spend 1 hour at the bar in week 1 with a test page (service worker, fullscreen, MP4). If it fails, budget a kiosk device for each screen | F-18, F-19, F-20 | Week 1 |
| Q2 | Hosting provider and server size | Deployment is part of the week 1 skeleton; Keycloak needs memory | **Size decided** (tech stack review): one VPS, 4 GB RAM minimum, 8 GB comfortable, Docker Compose, Keycloak with a container memory limit. Provider still open; check current prices before buying | F-06 | Week 1 |
| Q3 | How is the tenant resolved from the token? | Keycloak Organizations is fully supported since Keycloak 26 (verified), but using it means extra admin-API calls and two copies of membership to keep in sync | Use the verified `sub` claim and look up the organization in our `membership` table. No dependency on Keycloak Organizations. Still meets "tenant from a verified token". Revisit when invitations arrive | F-04 | Week 1 |
| Q4 | Date-only `validUntil` defaults to 23:59, but validUntil is exclusive | 23:59 exclusive drops the last minute and can cut night events short | Store next day 00:00 (exclusive), display it as "until end of day". Keep the time editable | F-14 | Week 3 |
| Q5 | Offline caching scope | Drives F-20 size | Cache the app shell, the last playlist response and every media file it references. Play from cache when offline. Delete files no longer referenced | F-20 | Week 4 |
| Q6 | Position constraints in playlist items | Atomic reorder needs a clear rule | Dense positions 0..n-1, rewritten by the server on every `PUT /items`; unique `(playlist_id, position)` | F-13 | Week 3 |
| Q7 | Activation code collisions | 32 characters ^ 6 ≈ 1 billion codes, but collisions still need handling | Random code from a 32-character alphabet; retry up to 5 times on a unique-constraint violation | F-15 | Week 4 |
| Q8 | Role permissions in detail | Needed to write method-security rules and tests | VIEWER read-only. EDITOR manages media, playlists and assignment. ORG\_ADMIN also manages screens, pairing and settings | F-04 | Week 1 |
| Q9 | Add `createdBy` and `updatedAt` to Media? | Cheap now, a migration later | Add both in V1 (and `updatedAt` on playlists and screens). Thumbnails stay deferred | F-01 | Week 1 |
| Q10 | Which media can be added to a playlist? | Not stated in the spec | READY media only. PENDING or FAILED media cannot be added | F-13 | Week 3 |
| Q11 | How do we set the bar's 12-screen override without an admin console? | Overrides are data, but there is no internal UI | A documented SQL runbook, run by the platform operator. No seed migration: the bar's organization ID only exists after its first login, and customer data does not belong in the schema history. An internal admin screen comes later | F-07 | Week 2 |
| Q12 | Final error code list | Contract-first needs it per slice | Start with QUOTA\_EXCEEDED, NAME\_ALREADY\_EXISTS, UPLOAD\_EXPIRED, STALE\_VERSION, INVALID\_FILE, VALIDATION\_FAILED; add codes per slice | F-03 | Ongoing |
| Q13 | Admin UI languages | Retrofitting i18n costs time | English only, with strings kept in one place so Bulgarian can be added later | F-05 | Week 1 |
| Q14 | Error tracking and uptime monitoring tools | Part of F-22 | Sentry free tier (verify current limits) plus one external uptime check on `/actuator/health` | F-22 | Week 5 |

Not blocking the MVP: product name (use a codename), prices and per-tier limits, billing provider, VAT and legal entity, inviting users. Video upload validation and duration probing move with the post-MVP video feature.

Two small inconsistencies in the specs are fixed: `playlist.version` is `bigint` in both the ER diagram and the SQL draft, and the specification now lists the same 14 business rules as the overview.

## Architecture decisions and cross-cutting work

The stack is settled and was reviewed in `Tech stack review.md`. Nine decisions are written up as ADRs in week 1, so reviewers can see the reasoning and later changes have a baseline. Most are already decided in the spec; ADR-005 and ADR-008 add details the spec leaves open, and ADR-009 comes from the tech stack review.

| ADR | Decision | Status |
| --- | --- | --- |
| ADR-001 | Modular monolith on Java 25 and Spring Boot 4.2 (Spring MVC with virtual threads), package-private module internals, boundaries verified with Spring Modulith | Decided |
| ADR-002 | Shared schema multi-tenancy with `organization_id`; tenant from a verified token, resolved through `membership` | Decided (resolution: proposed, Q3) |
| ADR-003 | Keycloak for OIDC, realm exported as JSON, container memory limit, server 4 GB minimum (8 GB comfortable); managed provider as fallback | Decided |
| ADR-004 | Direct-to-storage upload with presigned PUT; S3 API behind `MediaStorage`; R2 in production, MinIO locally | Decided |
| ADR-005 | Plans as data with one `EntitlementService`; quota reserved with an atomic conditional `UPDATE` through JdbcClient (JdbcClient also for item reorder and the cleanup job) | Decided (mechanism: proposed) |
| ADR-006 | Contract-first OpenAPI with generated TypeScript types and CI verification | Decided |
| ADR-007 | Player as a separate lightweight app: device token, ETag polling, local validity evaluation; React, or Preact if spike S-1 shows the bundle budget is missed | Decided (framework: after S-1) |
| ADR-008 | Player ETag is a hash of the response body, so any change (replace, archive, reorder, assignment) invalidates it | Proposed |
| ADR-009 | Caddy as the reverse proxy with automatic HTTPS | Decided |

**Atomic quota (ADR-005).** Reserve storage with one statement, for example `UPDATE organization SET storage_used_bytes = storage_used_bytes + :size WHERE id = :org AND storage_used_bytes + :size <= :limit`. Zero rows updated means `QUOTA_EXCEEDED`. This needs no locks and passes a parallel-upload test. Screen quota uses the same pattern or a count under a row lock on the organization.

**Cross-cutting work often missing from feature lists.** These are planned as tasks, not assumed:

- **Environments:** local (Compose), CI (Testcontainers), demo (VPS). Configuration through environment variables only.
- **Migrations:** Flyway only; `ddl-auto=validate`. Each slice adds its own migration.
- **Error handling:** one `@ControllerAdvice` returning Problem Details with stable codes. Built in F-03, used everywhere.
- **Module boundaries:** a Spring Modulith test (`ApplicationModules.verify()`) fails the build on access to another module's internals or on cycles between modules. Expected cycles to design around: `media` ↔ `playlist` (delete media removes items; adding items checks media) and `playlist` ↔ `screen` (delete dialog lists screens; assignment checks the playlist). Decide how to break them when F-12 and F-13 start.
- **Tenant guard:** every repository method takes `organizationId`. An ArchUnit test fails the build if a tenant repository is called without it.
- **Security tests:** a shared cross-tenant test fixture (two organizations) reused by every feature's integration tests.
- **Time:** one `Clock` bean injected everywhere, so validity and cleanup tests can control time.
- **Logging:** JSON logs with request ID. A log filter masks activation codes and tokens.
- **Docs:** README, ADRs and `CLAUDE.md` are updated in the same pull request as the code they describe.

## Roadmap

Six milestones run in sequence, and each ends with something working on the demo environment. The dates assume about 25 hours a week (around 7 weeks in total) and move whenever a milestone needs more time. Screens and the player come before full media management, so the product runs on a real bar screen early.

```mermaid
gantt
    title Production-ready MVP, target dates at about 25 hours a week
    dateFormat YYYY-MM-DD
    axisFormat %d %b
    section Milestones
    M0 Walking skeleton          :m0, 2026-11-23, 2026-12-03
    M1 Upload and quotas         :m1, 2026-12-03, 2026-12-09
    M2 Playlists and validity    :m2, 2026-12-09, 2026-12-16
    M3 Screens and player        :m3, 2026-12-16, 2026-12-25
    M4 Offline and hardening     :m4, 2026-12-25, 2027-01-04
    M5 Production-ready MVP      :m5, 2027-01-04, 2027-01-10
    section Gates
    Soft pilot at the bar        :milestone, 2026-12-24, 0d
    MVP release                  :milestone, 2027-01-09, 0d
```

Dates are pacing targets. M4 and M5 fall over Christmas and New Year, so expect them to stretch.

**Milestones and exit criteria** (each milestone is done only when its exit criteria are shown on the demo environment)

1. **M0 Walking skeleton** (target 23 Nov to 2 Dec, about 33 h): F-01 to F-06 plus the two spikes.
   - Exit: sign up, log in, see your organization from `GET /v1/admin/me` in the deployed admin UI. CI is green on main. The TV and R2 spikes are written up.
   - Learn: Spring Boot project setup and profiles, Flyway, Docker Compose, Testcontainers, GitHub Actions, Spring Modulith, OAuth2 resource server with JWT, Keycloak, running a Linux VPS behind Caddy.
2. **M1 Upload and quotas** (target 3 to 8 Dec, about 22 h): F-07, F-08.
   - Exit: upload 5 images at once to R2 from the demo site. Quota is enforced, including a parallel-upload test.
   - Learn: transaction boundaries, atomic SQL updates, concurrency tests, AWS SDK v2 and presigned URLs, validating files by content.
3. **M2 Playlists and validity** (target 9 to 15 Dec, about 23 h): F-12, F-13, F-14.
   - Exit: build an ordered playlist with validity windows. A stale save returns 409 with a clear message in the UI.
   - Learn: JPA relationships, optimistic locking, Bean Validation, `java.time` and time zones, contract-first API design.
4. **M3 Screens and player** (target 16 to 24 Dec, about 32 h): F-15 to F-19.
   - Exit: pair a real bar TV with a code, assign a playlist to several screens at once, and see expired items disappear. Soft pilot on 1 or 2 screens, online only.
   - Learn: a second Spring Security filter chain, hashing tokens, rate limiting, HTTP caching with ETags, a small browser app.
5. **M4 Offline, media management, security** (target 25 Dec to 3 Jan, about 35 h): F-20, F-09, F-10, F-11, F-21.
   - Exit: unplug the network and the player keeps playing. Rename, archive, replace and delete work with confirmation. Abandoned uploads are cleaned up. Rate limits and security headers are on.
   - Learn: service workers, scheduled jobs with `SKIP LOCKED`, side effects outside a transaction, CORS and security headers, dependency and image scanning.
6. **M5 Production-ready MVP** (target 4 to 9 Jan, about 20 h): F-22, F-23, F-24.
   - Exit: the end-to-end suite is green, metrics, alerts and backups work, a restore has been tested, README and ADRs are published, and all screens at the bar run on the product.
   - Learn: Actuator and Micrometer, backup and restore, end-to-end tests in CI, release tagging, writing ADRs.

**Critical path.** F-01 → F-04 → F-07 → F-08 → F-13 → F-17 → F-19 → F-20 → F-24. A slip on any of these moves the release date. F-05, F-06 and F-12 can run alongside, and F-09, F-10, F-11 and F-21 can move without moving the date.

**If a milestone runs long.** Move its target dates and keep the Definition of Done; nothing is cut. If you want the full bar rollout sooner, F-10, F-11 and the metrics part of F-22 can follow the rollout, because none of them affects what plays on the screens.

## Feature specs

Each feature below has its requirements, dependencies, an estimate in ideal hours, user stories with acceptance criteria written as Given/When/Then, and tasks of a day or less. Tick tasks off here as they merge. Business rules are listed as BR-n (numbering from the overview).

### E1 Foundation

#### F-01 Local environment and schema baseline

**Milestone:** M0 · **Priority:** Must · **Estimate:** 4 h · **Requirements:** REQ-006, REQ-008 · **Depends on:** none · **Decisions:** Q9

*As a developer, I want one command to start every dependency, so that each slice runs the same way locally and in CI.*

- Given a clean clone, when I run `docker compose up`, then PostgreSQL, MinIO (bucket and CORS set) and Keycloak (realm imported) report healthy.
- Given the API starts, when Flyway runs, then V1 is applied and Hibernate schema validation passes.

* [ ] Compose file with health checks for PostgreSQL, MinIO, Keycloak
* [ ] Keycloak realm JSON: public `admin-ui` client with PKCE, self-registration, email verification on
* [ ] MinIO init: bucket, CORS rule for PUT from the admin origin, path-style access
* [ ] `V1__init.sql` from the draft, plus `created_by` and `updated_at` (Q9) and the FREE plan seed
* [ ] Profiles `local`, `ci`, `prod`; `ddl-auto=validate`
* [ ] `api/` on Java 25 and Spring Boot 4.2 (currently Java 21 and Boot 4.1.2); `spring.threads.virtual.enabled=true`
* [ ] Commands section in `CLAUDE.md`

#### F-02 CI pipeline

**Milestone:** M0 · **Priority:** Must · **Estimate:** 4 h · **Requirements:** REQ-053 (verification step) · **Depends on:** F-01

*As the developer, I want every pull request checked automatically, so that main is always deployable.*

- Given a pull request, when it is pushed, then build, unit and integration tests, lint and type checks for both UIs, OpenAPI lint and the dependency scan all run, and any failure blocks the merge.
- Given main is green, then the README shows a passing badge.

* [ ] PR workflow: Maven build, tests with Testcontainers (shared PostgreSQL and MinIO containers)
* [ ] Frontend jobs: lint, type check, build for `admin-ui` and `player-ui`
* [ ] OpenAPI lint and dependency scan
* [ ] Branch protection on main; badge in README

#### F-03 API foundation

**Milestone:** M0 · **Priority:** Must · **Estimate:** 6 h · **Requirements:** REQ-006, REQ-053, REQ-054 · **Depends on:** F-01 · **Decisions:** Q12

*As a client developer, I want one contract and one error format, so that the admin UI and player handle every failure the same way.*

- Given invalid input, when any endpoint is called, then it returns 400 Problem Details with code `VALIDATION_FAILED` and field-level errors.
- Given a resource that does not exist or belongs to another organization, then the 404 response is identical in both cases.
- Given a list request above the maximum page size, then the size is capped at 100 and results use a stable default sort.
- Given a response from the backend, when integration tests run, then it is validated against `openapi.yaml`.

* [ ] `contracts/openapi.yaml` skeleton: `/v1`, admin JWT and device-token security schemes, Problem schema, error code enum, pagination parameters
* [ ] TypeScript type generation script for both UIs
* [ ] Contract validation of requests and responses in integration tests
* [ ] `@ControllerAdvice` that returns Problem Details
* [ ] Request ID filter, JSON logs, masking of codes and tokens
* [ ] `Clock` bean, pagination helper
* [ ] Spring Modulith dependency and a `ApplicationModules.verify()` test

#### F-04 Authentication, tenancy and organization provisioning

**Milestone:** M0 · **Priority:** Must · **Estimate:** 7 h · **Requirements:** REQ-001, 002, 004, 005, 006, 007 · **Rules:** BR-1 · **Depends on:** F-01, F-03 · **Decisions:** Q3, Q8

*As a new venue owner, I want to sign up and land in my own organization, so that I can start without contacting anyone.*

- Given a first login with a verified email, when the UI calls `GET /v1/admin/me`, then one organization, one ORG\_ADMIN membership and one FREE subscription are created.
- Given two parallel first calls for the same user, then exactly one organization exists afterwards.
- Given a user of organization A, when they request any resource of organization B, then the response is 404.
- Given a VIEWER, when they call a write endpoint, then the response is 403. Without a token, it is 401.

* [ ] Resource server configuration (issuer, audience, clock skew)
* [ ] Tenant resolver: `sub` → membership → organization (Q3); unique index on `external_user_id` (one organization per user in the MVP)
* [ ] Idempotent provisioning (insert on conflict, then read)
* [ ] `GET /v1/admin/me`: contract, then implementation
* [ ] Role matrix with `@PreAuthorize` (Q8)
* [ ] Two-organization test fixture reused by every later feature; tests for 401, 403, cross-tenant 404 and parallel provisioning

#### F-05 Admin UI shell

**Milestone:** M0 · **Priority:** Must · **Estimate:** 5 h · **Requirements:** REQ-003, REQ-058 · **Depends on:** F-04 · **Decisions:** Q13

*As an operator, I want to log in and see my organization in a dark interface, so that I can work in a dark venue.*

- Given I am logged out, when I open the admin UI, then I am sent to Keycloak and back with Authorization Code + PKCE, and the token stays in memory only.
- Given I am logged in, then the header shows my organization, role and plan, and the theme is dark by default.
- Given a viewport under 1024 px, then navigation moves into a drawer.

* [ ] React + TypeScript app with an OIDC client library and silent token renewal
* [ ] API client on generated types; Problem Details shown as readable messages
* [ ] Layout and routes: Media, Playlists, Screens, Settings
* [ ] Shared components: status badge, confirmation dialog listing affected items, empty states

#### F-06 Demo deployment

**Milestone:** M0 · **Priority:** Must · **Estimate:** 5 h · **Depends on:** F-02 · **Decisions:** Q2

*As a portfolio reviewer, I want a live demo, so that I can try the product without installing it.*

- Given a merge to main, then images are built, pushed and deployed, and the health check is green within 10 minutes.
- Given any public hostname (admin, API, player, auth), then it serves HTTPS with a valid certificate.

* [ ] VPS (4 GB minimum, Q2), DNS, Caddy with automatic HTTPS (ADR-009); proxy headers set for Keycloak and the API
* [ ] Production compose file with a Keycloak memory limit; secrets from environment only
* [ ] Deploy job on main
* [ ] R2 bucket, a token scoped to that bucket, CORS rule, public base URL

#### Week 1 spikes (2 h)

- [ ] **S-1 Real TV check (Q1):** a test page at the bar checks fullscreen, service worker, local storage, JPEG and PNG display, MP4 playback, and screensaver behaviour after an hour. Output: a go or no-go note with the TV models.
- [ ] **S-2 R2 presigned PUT:** presign with Content-Type and Content-Length, PUT from the browser through CORS, HEAD, read through the public URL. Output: a working snippet and any R2 quirks.

### E2 Plans and entitlements

#### F-07 Plans, entitlements and quotas

**Milestone:** M1 · **Priority:** Must · **Estimate:** 8 h · **Requirements:** REQ-009 to REQ-015 · **Rules:** BR-3, BR-9, BR-12, BR-13 · **Depends on:** F-04 · **Decisions:** Q11

*As the product owner, I want limits to come from plan data and per-organization overrides, so that I can give the bar 12 screens without a code change.*

- Given a FREE organization with the override `max_screens = 12`, when any limit is checked, then the EntitlementService returns 12 screens and the FREE values for everything else.
- Given code that checks a limit, then it asks for an entitlement key, never a plan code (enforced by an ArchUnit rule).

*As an editor, I want uploads that would exceed my storage to fail cleanly, so that I am never left with half-saved files.*

- Given 10 MB of storage left, when two 8 MB uploads start in parallel, then exactly one is reserved and the other fails with `QUOTA_EXCEEDED`.
- Given an organization whose usage is above a newly lowered limit, then nothing is deleted or switched off, and only new screens and uploads are blocked.
- Given the Settings page, then it shows screens used and allowed, and storage used and allowed.

* [ ] `EntitlementService` with typed keys; override values parsed and validated
* [ ] Atomic storage reservation and release (conditional `UPDATE` with JdbcClient, see ADR-005)
* [ ] Screen quota check inside the screen-create transaction
* [ ] Development flag that lifts limits in the `local` profile only
* [ ] Usage block in `GET /v1/admin/me`; Settings page with usage bars
* [ ] SQL runbook for overrides (Q11)
* [ ] Tests: overrides, parallel reservation (BR-9), lowered limit keeps data (BR-12), screen limit (BR-3)

### E3 Media

#### F-08 Direct upload and media list

**Milestone:** M1 · **Priority:** Must · **Estimate:** 14 h · **Requirements:** REQ-008, REQ-016 to REQ-020 · **Rules:** BR-1, BR-8, BR-9 · **Depends on:** F-07, spike S-2

*As an editor, I want to drop a night's posters at once and watch each file upload, so that I can load content in minutes.*

- Given 8 files dropped, then at most 3 upload at a time, each shows its own progress, and a failed file can be retried alone.
- Given an uploaded file, then it appears in the media list with its preview and status badge.

*As the platform, I want every file checked before it is used, so that only real images reach the screens.*

- Given a JPEG within limits, when upload starts, then a PENDING row is created, quota is reserved and a presigned PUT URL valid for about 15 minutes is returned, bound to the key, Content-Type and Content-Length.
- Given a file above the plan's max image size, then the response is 413. Given an unsupported type, it is 400 `INVALID_FILE`. Given a taken name, it is 409 `NAME_ALREADY_EXISTS`.
- Given a stored object whose size matches and whose magic bytes are JPEG or PNG, when finalize is called, then the media becomes READY with width and height, and only then gets a public URL.
- Given a renamed non-image file, when finalize is called, then the object is deleted, the media becomes FAILED and the quota is released.
- Given finalize is called twice, then the second call returns the same result and quota is counted once. Given it is called after `uploadExpiresAt`, the response is `UPLOAD_EXPIRED`.
- Given dimensions above the configured maximum (proposed 10,000 px per side), then the upload is rejected.

* [ ] `MediaStorage` interface and S3 implementation: presign PUT, HEAD, ranged read, delete, public URL
* [ ] Contracts for initiate, complete, list, get
* [ ] Initiate: role, type, size and name checks, quota reservation, PENDING row
* [ ] Finalize: HEAD, header bytes, magic-byte check, dimension decode, idempotency
* [ ] `GET /v1/admin/media` with paging and status filter
* [ ] UI upload queue on XHR with concurrency 3, progress and retry; library grid with previews and badges
* [ ] MinIO integration tests: happy path, wrong magic bytes, size mismatch, double finalize, parallel quota, cross-tenant finalize returns 404

#### F-09 Media management: rename, archive, delete

**Milestone:** M4 · **Priority:** Must · **Estimate:** 10 h · **Requirements:** REQ-015, REQ-021 to REQ-023, REQ-026 · **Rules:** BR-4, BR-7, BR-8, BR-13 · **Depends on:** F-08, F-13

*As an editor, I want to rename, archive and delete media safely, so that the library stays tidy without breaking screens.*

- Given media named "Menu", when another item is renamed "menu", then the response is 409 `NAME_ALREADY_EXISTS`. The original filename never changes.
- Given archived media, then it stays in its playlists greyed out, the player skips it, and it still counts toward storage. Restore makes it READY again.
- Given media used in 2 playlists, when I delete it, then the dialog names both playlists. On confirm, its items are removed and both playlist versions go up in one transaction, storage is freed, and the object is deleted (a failed delete is retried by F-11).

* [ ] `PATCH /v1/admin/media/{id}` for rename, archive, restore; `DELETE` with a usage lookup endpoint for the dialog
* [ ] Transactional delete; object deletion after commit, with a retry record on failure
* [ ] UI: inline rename, archive and restore actions, delete dialog listing playlists, filter by status
* [ ] Tests: BR-4 (media part), BR-7, BR-8, BR-13

#### F-10 Replace file

**Milestone:** M4 · **Priority:** Should · **Estimate:** 5 h · **Requirements:** REQ-024 · **Depends on:** F-08, F-09

*As an editor, I want to replace a menu image without rebuilding playlists, so that a price change takes one upload.*

- Given an upload whose name already exists, then the UI offers "Replace" alongside "Rename".
- Given a confirmed replace that passes validation, then the media ID and playlist items are unchanged, a new storage key is used, players get a new ETag, the old object is deleted afterwards, and storage changes by the size difference.
- Given a replacement that fails validation, then the original stays untouched.

* [ ] Replace mode on initiate and finalize (new key, swap on success)
* [ ] UI choice on name clash
* [ ] Tests: references kept, ETag changes, failed replace leaves the original

#### F-11 Upload cleanup job

**Milestone:** M4 · **Priority:** Should · **Estimate:** 4 h · **Requirements:** REQ-025 · **Depends on:** F-08

*As the operator of the platform, I want abandoned uploads cleaned up, so that quota and storage stay accurate.*

- Given a PENDING upload past `uploadExpiresAt`, when the job runs (every 15 minutes), then it becomes ABANDONED, its quota is released and its object is deleted if it exists.
- Given an earlier object deletion that failed, then the job retries it until it succeeds.

* [ ] Migration: object-deletion retry table
* [ ] Scheduled job with `FOR UPDATE SKIP LOCKED` through JdbcClient, driven by the `Clock` bean
* [ ] Tests with a controlled clock

### E4 Playlists and validity

#### F-12 Playlist management

**Milestone:** M2 · **Priority:** Must (duplicate: Could) · **Estimate:** 5 h · **Requirements:** REQ-028, REQ-034 · **Rules:** BR-4, BR-8 · **Depends on:** F-04

*As an editor, I want separate playlists for menus and events, so that each screen shows the right kind of content.*

- Given a new playlist, then a name and an orientation are required. A name that differs only in case from an existing one returns 409.
- Given a playlist assigned to 4 screens, when I delete it, then the dialog names the 4 screens. After confirming, those screens have no playlist and show the dark fallback.
- Given "Duplicate", then a copy named "\<name> (copy)" with the same items is created.

* [ ] Contract and CRUD endpoints
* [ ] UI list, create dialog, delete dialog listing screens, duplicate action
* [ ] Tests: BR-4 (playlist part), BR-8, cross-tenant 404

#### F-13 Playlist items editor

**Milestone:** M2 · **Priority:** Must · **Estimate:** 12 h · **Requirements:** REQ-029 to REQ-033 · **Rules:** BR-5, BR-10, BR-14 · **Depends on:** F-12, F-08 · **Decisions:** Q6, Q10

*As an editor, I want to add, order and time slides in one screen and save once, so that changes reach the TVs immediately.*

- Given playlist version 4, when I save the full ordered list with version 4, then it is stored with positions 0 to n-1 and version 5.
- Given someone saved in the meantime, when I save with version 4, then the response is 409 `STALE_VERSION`. The UI says the playlist changed elsewhere and offers to reload, keeping my unsaved list visible.
- Given an empty list, then saving is valid. Given the same media twice, both items are kept.
- Given portrait media in a landscape playlist, then it saves with a warning badge (BR-5).
- Given media that is not READY or belongs to another organization, then it cannot be added.
- Given a new image item, then its duration defaults to 10 seconds (proposed) and can be edited.

* [ ] Contract: `GET` playlist with items, including media status, derived orientation and computed `expired` flag; `PUT .../items` with version
* [ ] Replace-all save in one transaction with a version check (item rewrite with JdbcClient, ADR-005)
* [ ] UI: media picker, drag and keyboard reorder, duration input, remove, unsaved-changes state, warnings
* [ ] Tests: parallel saves (BR-14), orientation warning (BR-5), positions, tenancy

#### F-14 Validity windows

**Milestone:** M2 · **Priority:** Must · **Estimate:** 6 h · **Requirements:** REQ-035 to REQ-037 · **Rules:** BR-2, BR-6, BR-7 · **Depends on:** F-13 · **Decisions:** Q4

*As an event manager, I want each poster to have a start and end, so that past events disappear without anyone remembering to remove them.*

- Given `validFrom` equal to or after `validUntil`, then the save fails with a field-level error.
- Given the organization time zone Europe/Sofia and a date-only end of 20 Dec, then `validUntil` is stored as 2026-12-20T22:00Z (21 Dec 00:00 local, exclusive) and shown as "until end of 20 Dec" (Q4).
- Given an item whose window has ended, then it shows greyed out as "Expired" with a cleanup suggestion, and is never removed automatically.
- Given a window that crosses a daylight-saving change, then the stored instants match the local times entered.

* [ ] Date and time inputs that show the organization time zone; time always visible and editable
* [ ] Organization time zone setting in Settings (default taken from the browser at signup)
* [ ] Computed `expired` flag from the `Clock` bean
* [ ] Tests: BR-2, date-only defaults, daylight-saving case, expired is computed

### E5 Screens and pairing

#### F-15 Screens and activation codes

**Milestone:** M3 · **Priority:** Must · **Estimate:** 6 h · **Requirements:** REQ-038, REQ-039, REQ-042, REQ-043 · **Rules:** BR-3, BR-4, BR-8 · **Depends on:** F-07 · **Decisions:** Q7

*As an organization admin, I want to register each TV once and get a short code for it, so that the installer can pair it in seconds.*

- Given a new screen, then it gets an immutable ID and a 6-character code without 0, O, 1 or I, unique across all organizations. Only admins see the code.
- Given a FREE organization with 3 screens (paired or not) and no override, when a 4th is created, then it fails with `QUOTA_EXCEEDED`.
- Given a paired screen, when the code is regenerated, then the old device token stops working and the state becomes REVOKED until a device pairs again.
- Given a screen is deleted, then its quota slot is freed and its token is revoked.
- Given the screen list, then each row shows orientation, playlist, pairing state and an orientation-mismatch warning if any.

* [ ] Contract and CRUD endpoints; `POST .../activation-code`
* [ ] Code generator using a secure random source, retried on collision (Q7)
* [ ] UI: list, create dialog, large copyable code view, regenerate with confirmation
* [ ] Tests: BR-3, BR-4 (screen part), BR-8, code alphabet, code hidden from VIEWER and EDITOR

#### F-16 Bulk playlist assignment

**Milestone:** M3 · **Priority:** Must · **Estimate:** 4 h · **Requirements:** REQ-040, REQ-041 · **Rules:** BR-5 · **Depends on:** F-15, F-12

*As a venue owner, I want to send one playlist to 10 screens at once, so that a menu change takes one click.*

- Given 10 selected screens and a playlist, when I assign, then all 10 change in one transaction and the response lists any orientation mismatches as warnings.
- Given one screen ID from another organization in the request, then the whole request returns 404 and nothing changes.
- Given "No playlist", then the selected screens are unassigned and show the fallback.
- Given an assignment, then each player picks it up on its next poll (proposed: within 30 seconds).

* [ ] `POST /v1/admin/screens/assign-playlist`
* [ ] UI multi-select with an action bar
* [ ] Tests: all-or-nothing, warnings, tenancy

#### F-17 Pairing and device token

**Milestone:** M3 · **Priority:** Must · **Estimate:** 6 h · **Requirements:** REQ-042, REQ-044, REQ-055 · **Rules:** BR-1 · **Depends on:** F-15

*As an installer at the TV, I want to type a code and be done, so that I never touch the TV again.*

- Given a valid code, when the player calls `POST /v1/player/pair`, then it gets a random 256-bit token once. Only its hash is stored, and the screen becomes PAIRED.
- Given a second device enters the same code, then the first device's token stops working (last pairing wins).
- Given wrong codes, then each gets the same generic error, and after 10 attempts a minute from one IP the response is 429.
- Given a device token, then it works only on `/v1/player/**` and admin endpoints reject it with 401.
- Given any pairing request, then neither the code nor the token appears in logs.

* [ ] Separate security filter chain for device tokens
* [ ] Pair endpoint, token hashing, state changes
* [ ] In-memory rate limiter on pairing
* [ ] Tests: last pairing wins, revoked token, scope, rate limit, log masking

### E6 Player

#### F-18 Player app: pairing screen and polling

**Milestone:** M3 · **Priority:** Must · **Estimate:** 6 h · **Requirements:** REQ-044, REQ-045, REQ-052 · **Depends on:** F-17, spike S-1

*As an installer, I want a pairing screen I can use with a TV remote, so that no keyboard or mouse is needed.*

- Given no stored token, when `/player` opens, then a large, high-contrast pairing screen appears and works with the remote's arrows and OK button.
- Given a valid code, then the token is stored in the browser and playback starts without a reload.
- Given a stored token, then the player polls `GET /v1/player/playlist` every 30 seconds (proposed) with `If-None-Match`, and a 304 changes nothing.
- Given a 401 (token revoked), then the token is cleared and the pairing screen returns.
- Given a network error, then the current content keeps playing and polling backs off.

**Server side.** The ETag covers the playlist content only, not the server time, or every response would be new. The player reads server time from the HTTP `Date` header, which is present on 200 and 304 alike. This refines ADR-008.

- [ ] `GET /v1/player/playlist`: items with media URL, type, duration, validity, archived flag; `showWatermark`; ETag over content
- [ ] Player app scaffold (Vite; React, or Preact if S-1 shows the budget is missed, ADR-007) with a bundle budget (proposed: under 100 KB gzipped)
- [ ] Pairing screen with remote-friendly focus handling
- [ ] Poller with backoff; 401 handling
- [ ] Tests: 200 then 304, ETag changes on reorder, archive and assignment

#### F-19 Playback engine

**Milestone:** M3 · **Priority:** Must · **Estimate:** 10 h · **Requirements:** REQ-046 to REQ-049 · **Rules:** BR-6, BR-7, BR-11 · **Depends on:** F-18

*As a venue owner, I want screens to show only current content and never a bright error, so that the venue always looks right.*

- Given the TV clock is 2 hours wrong, then validity windows are still applied correctly using `offset = serverTime - deviceTime`.
- Given a playlist, then only items inside their window, READY and not archived are played, in position order, each for its duration.
- Given nothing is playable (no playlist, empty, or all expired or archived), then a dark, low-brightness fallback shows, with no logos or bright text.
- Given any image, then it is shown whole with black letterboxing, never cropped.
- Given `showWatermark` is true, then a small watermark is drawn in a corner.
- Given a slide change, then the next image is preloaded and there is no white flash.
- Given a new playlist arrives, then it takes over after the current slide (proposed).

* [ ] Clock offset calculation
* [ ] Pure evaluation function with table-driven unit tests (windows, statuses, boundaries: validFrom inclusive, validUntil exclusive)
* [ ] Renderer with preloading, fit/contain, fallback and watermark
* [ ] 8-hour soak test on the test device, checking memory

#### F-20 Offline caching and resilience

**Milestone:** M4 · **Priority:** Must · **Estimate:** 10 h · **Requirements:** REQ-050, REQ-051 · **Depends on:** F-19 · **Decisions:** Q5

*As a venue owner, I want screens to keep playing when the Wi-Fi drops, so that the bar never shows an error.*

- Given the network drops, then the player keeps playing the cached playlist and keeps evaluating windows with the last known offset.
- Given the TV restarts while offline, then the app, the last playlist and its media all load from cache.
- Given a new playlist, then its media is downloaded before the switch, and files no longer referenced are removed from the cache.
- Given 05:00 local time (proposed, when the bar is closed), then the player reloads itself.
- Given the browser has no service worker support (from S-1), then the player still works online and keeps content in memory.

* [ ] Service worker: app shell precache, cache-first for media (URLs are immutable), last playlist response cached
* [ ] Prefetch before switch; evict unreferenced files; handle storage limits
* [ ] Nightly reload
* [ ] Automated offline test in a headless browser, plus a manual test script for the real TV

### E7 Production readiness

#### F-21 Security hardening

**Milestone:** M4 · **Priority:** Must (image scan: Should) · **Estimate:** 6 h · **Requirements:** REQ-055, REQ-056 · **Depends on:** F-06, F-17

*As the product owner, I want the basic attack surface closed before real venues rely on it.*

- Given upload initiation, then each user is limited (proposed: 30 a minute) and gets 429 above it. Pairing limits come from F-17.
- Given signup and login, then Keycloak brute-force protection and email verification are on.
- Given any response, then HSTS, a content security policy, `X-Content-Type-Options` and `frame-ancestors` are set.
- Given a request to the admin API from any origin other than the admin UI, then CORS rejects it.
- Given a critical vulnerability in a dependency or image, then CI fails.

* [ ] Upload rate limiter; Keycloak realm security settings
* [ ] Security headers for API, admin UI and player
* [ ] CORS per surface (admin origin, player origin)
* [ ] Dependency scan gating; container image scan; secret scanning on the repository
* [ ] Walk through the security checklist from the overview and record the result

#### F-22 Observability and operations

**Milestone:** M5 · **Priority:** Should (backups: Must) · **Estimate:** 6 h · **Requirements:** REQ-057 · **Depends on:** F-06 · **Decisions:** Q14

*As the person on call, I want to know when something breaks and be able to recover data, so that a bad night doesn't lose the bar's content.*

- Given the running API, then health, readiness and liveness endpoints respond, and metrics cover request rate and latency, upload failures, quota rejections and pairing attempts.
- Given a night passes, then a database backup is written to a separate bucket and kept for 14 days (proposed). A restore has been tested once and written down.
- Given an unhandled error, then it reaches error tracking. Given the API is down, an uptime check raises an alert.

* [ ] Actuator endpoints and custom metrics
* [ ] Nightly backup job and restore runbook
* [ ] Error tracking and uptime check

#### F-23 Documentation and portfolio

**Milestone:** M5 · **Priority:** Must · **Estimate:** 6 h · **Depends on:** all features

*As a portfolio reviewer, I want to understand the system in 10 minutes, so that I can judge the engineering quickly.*

- Given the README, then it has architecture diagrams, run instructions, the live demo link, the CI badge and a short feature tour.
- Given ADR-001 to ADR-009, then each is published with context, decision and consequences.
- Given the demo environment, then Swagger UI shows the published OpenAPI file.

* [ ] README with diagrams and a feature tour
* [ ] ADRs finalized (ADR-001 to ADR-009)
* [ ] Swagger UI on the demo
* [ ] Demo seed data and a 3-minute demo script
* [ ] `CLAUDE.md` with Definition of Done and architecture rules

#### F-24 End-to-end tests and release

**Milestone:** M5 · **Priority:** Must · **Estimate:** 8 h · **Depends on:** F-20, F-21

*As the developer, I want one test that walks the whole product, so that I can release with confidence.*

- Given a clean environment, when the end-to-end suite runs, then it covers signup, upload, playlist with a validity window, screen creation, player pairing, and the player showing the image.
- Given the release checklist is complete, then v1.0.0 is tagged and every screen at the bar runs on the product.

* [ ] End-to-end suite in CI (upload, playlist, pairing, player fetch)
* [ ] Release checklist: migrations reviewed, backups verified, secrets rotated from development values
* [ ] Rollout to all bar screens with the override set to 12
* [ ] Tag v1.0.0; release notes

### Post-MVP backlog

The Public launch gate comes first because self-service signup is already live after the MVP. After that, screen groups lead, as the spec says. Sizes are rough: S under 8 h, M 8 to 20 h, L over 20 h.

| Order | Item | Why here | Size |
| --- | --- | --- | --- |
| 1 | Fixes and polish from the bar's feedback | Real use always finds gaps | S to M |
| 2 | Public launch gate: single-use activation codes with expiry, account and data deletion, terms, privacy policy, takedown process, idle Free account cleanup, audit log | Needed before signup is promoted publicly | L |
| 3 | Screen groups (group playlist; the screen's own playlist wins) | First post-MVP item in the spec; needed by multi-venue customers | M |
| 4 | Video (MP4, H.264 + AAC) with server-side probing | Most-asked content type after images | M |
| 5 | Screen on and off schedules | Bars close at night; saves power and screen life | M |
| 6 | Heartbeats and online/offline status | Answers "what plays where" without walking to the TV | M |
| 7 | Thumbnails | Admin UI speed once libraries grow | S |
| 8 | Business-day-ends-at setting | Fixes night events that cross midnight | S |
| 9 | MENU content type and templates | Removes the designer step | L |
| 10 | Invitations and extra users | Staff accounts for larger venues | M |
| 11 | Billing behind its interface, with webhooks | Only after legal and tax setup | L |
| 12 | AI assistant on structured content | Depends on MENU content | L |
| 13 | CDN, private media delivery | When traffic or abuse requires it | M |

## Traceability

Every requirement maps to a feature in the Requirements inventory (its Feature column). This table covers the other half: each business rule, the features that implement it and the test that proves it. Numbering follows the 14 rules in the overview and the specification. "Expired is computed, not stored" is part of BR-7 and covered by F-14.

| Rule | Statement (short) | Features | Proving test |
| --- | --- | --- | --- |
| BR-1 | Everything scoped to the caller's organization; others' data returns 404 | F-04, every API feature | Cross-tenant 404 test per resource with the shared two-organization fixture; ArchUnit rule on repositories |
| BR-2 | validFrom before validUntil | F-14 | API validation test and database constraint test |
| BR-3 | Screen count within entitlement | F-07, F-15 | Extra screen fails; deleting a screen frees the slot; override raises the limit |
| BR-4 | Delete cascades: media → items, playlist → unassign, screen → slot and token | F-09, F-12, F-15 | One integration test per cascade |
| BR-5 | Orientation mismatch warns, never blocks | F-13, F-16 | Save and assign succeed with warnings in the response |
| BR-6 | No playable items behaves like an empty playlist | F-19 | Player evaluation unit test returns the fallback |
| BR-7 | Archived and expired items stay, greyed out, and are skipped | F-09, F-14, F-19 | Admin API flags test and player skip test |
| BR-8 | Names unique per organization, case-insensitive | F-09, F-12, F-15 | 409 test, including two parallel creates |
| BR-9 | Atomic quota counters | F-07, F-08 | Parallel upload test never exceeds the limit |
| BR-10 | Edits take effect immediately | F-13, F-18 | Save, then the player endpoint returns a new ETag |
| BR-11 | Fit/contain; dark fallback | F-19 | Renderer component test and a visual check on the real TV |
| BR-12 | Never switch off content or delete data on downgrade | F-07 | Lowered limit keeps all data and playback; only new items are blocked |
| BR-13 | Archived media counts toward storage | F-07, F-09 | Storage usage unchanged after archive |
| BR-14 | Stale playlist version returns 409 | F-13 | Two parallel saves; the second gets `STALE_VERSION` |

## Risk register

The highest risk is the TV browsers, and spike S-1 tests a real TV in week 1. A longer schedule is likely but costs little now that the dates are targets.

| # | Risk | Likelihood | Impact | Mitigation | Early warning |
| --- | --- | --- | --- | --- | --- |
| R1 | Schedule stretches over the holidays or while learning new tools | High | Low | Dates are targets; weekly review of actual against planned hours; the Definition of Done never drops | A milestone more than a week behind its target |
| R2 | TV browsers too limited, or they show screensavers or leave the page | Medium | High | Spike S-1 in week 1; kiosk device per screen as fallback | S-1 fails on service worker or fullscreen |
| R3 | Keycloak memory and operations load on a small VPS | Medium | Medium | Measure memory in week 1; container memory limit; server 4 GB minimum, 8 GB comfortable; managed provider as fallback | Over 70% memory used on the demo server |
| R4 | R2 presigned PUT behaves differently from MinIO | Low | High | Spike S-2 against real R2 before F-08 | S-2 needs workarounds |
| R5 | Open signup turns the product into a free file host | Medium | Medium | Size caps, rate limits, file checks; a flag that switches signup off; launch gate before promotion | Storage growth from unknown accounts |
| R6 | Pilot feedback grows the scope | High | Medium | Feedback goes to the backlog unless it blocks playback | New Must items after 24 Dec |
| R7 | Browser storage on TVs too small for offline media | Medium | Medium | Measure in S-1; evict unreferenced files; FREE plan caps storage at 500 MB | Cache write errors in the player |
| R8 | Date-only expiry cuts a night event short | Medium | Medium | Q4 default; time always editable; business-day-ends-at later | Bar staff report early disappearances |
| R9 | Reusable activation code is weaker than single-use pairing | Low | Medium | Rate limit, code shown only to admins, regenerate; single-use at the launch gate | Repeated failed pairing attempts |
| R10 | Free-tier storage cost grows with users | Low | Low | Per-plan quotas; idle account cleanup at the launch gate | R2 usage near the free allowance |

Charging customers needs legal and tax setup first (company status, VAT, terms). It is outside the MVP and tracked in the backlog.

## Definition of Ready, Definition of Done and working agreements

A feature starts only when it is Ready and counts only when it is Done. This answers the spec's open question on Definition of Done. Both lists are also kept in `docs/coding-standards.md`, which `CLAUDE.md` loads; change them in both places.

**Definition of Ready** (before work on a feature starts)

- Its requirements are mapped, and its acceptance criteria are written as Given/When/Then.
- Questions that block it are answered, or their recommended default is accepted.
- The OpenAPI change for the feature is drafted.
- Every task is a day or less.

**Definition of Done** (for each feature)

- The OpenAPI contract is updated, and the backend passes contract validation.
- A Flyway migration is added if the schema changes; there are no manual schema edits.
- Unit and integration tests pass, including cross-tenant 404 and role tests for every new endpoint.
- Every business rule the feature touches has its proving test (see Traceability).
- The UI handles loading, empty and error states, works in dark mode, and asks for confirmation before destructive actions.
- CI is green, with no new critical lint or scan findings.
- The change is reviewed (self-review checklist or AI review) and merged to main.
- It is deployed to the demo environment, and its acceptance criteria are checked there.
- README, ADRs and `CLAUDE.md` are updated where the change affects them; the feature's tasks are ticked in this plan.

**Working agreements**

- **Weekly review (Sunday, 30 minutes):** compare actual and planned hours, check the critical path, and move the target dates if needed.
- **Track actual hours per feature** to recalibrate the estimates after M1.
- **Small pull requests:** one branch per feature, under about 400 changed lines where possible.
- **Milestone demo:** show the friend the result of each milestone on the demo environment; their feedback goes to the backlog (R6).
- **Decisions:** once an open question is answered, record it in the Open questions table and the matching ADR the same day.
