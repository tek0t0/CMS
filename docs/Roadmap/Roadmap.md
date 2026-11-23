# Digital Signage CMS — Development Plan

Nov 20, 2026 · @Stoyan Mitev · restructured 23 Nov 2026

## Executive summary

The goal is a working, production-ready multi-tenant MVP, built end to end as hands-on practice in Java 25, Spring Boot 4, PostgreSQL, CI/CD and the full development cycle. There is no hard deadline: quality and understanding come before speed, and the dates in this plan are pacing targets, not commitments. The plan has 6 milestones and 34 features (including 2 spikes, 1 chore and 2 docs items) covering 58 requirements and all 14 business rules.

**This file holds the plan, not the feature details.** Every feature has its own file in `docs/features/`, and the feature ID is its execution order (F-01 to F-34; every dependency has a lower number). Requirements, acceptance criteria, tasks and tests live only there. See `docs/features/README.md` for the ordered index.

**Scope stays whole.** The full MVP is estimated at about 172 hours, roughly 7 weeks at 25 hours a week. With no fixed date, nothing is cut. If a milestone takes longer, the target dates move and the Definition of Done stays the same.

**How we deliver**

- **Walking skeleton first.** M0 ends with login, organization provisioning, one API call, CI and a deployed demo environment. Nothing else gets built on an undeployed base.
- **Small vertical slices.** Each feature ships with its contract, migration, code and tests. Large features are split into backend and UI parts so each stays reviewable.
- **Risk first.** Two one-hour spikes run in M0: the R2 presigned PUT check (F-09) and the real-TV browser check (F-10). Both can change the plan if they fail.
- **Contract first.** The OpenAPI change for a feature is written and reviewed before its controller.
- **Two release gates.** *Demo MVP* (end of M5) is a live product with the friend's bar as the first tenant. *Public launch* (after the MVP) adds what open signup needs: single-use activation codes, account and data deletion, legal pages and abuse monitoring.

## Requirements inventory

The two spec files give 58 requirements: 45 Must, 8 Should, 5 Could. Each one maps to a feature, so nothing in the spec is dropped quietly. **The requirement text lives in the feature file** listed in the last column. Priorities use MoSCoW and apply to the Demo MVP.

| ID | Area | Priority | Feature |
| --- | --- | --- | --- |
| REQ-001 | Auth | Must | F-06 |
| REQ-002 | Auth | Must | F-06 |
| REQ-003 | Auth | Must | F-07 |
| REQ-004 | Auth | Must | F-06 |
| REQ-005 | Auth | Must | F-06 |
| REQ-006 | Tenancy | Must | F-03, F-05, F-06 |
| REQ-007 | Tenancy | Must | F-06 |
| REQ-008 | Tenancy | Must | F-03, F-12 |
| REQ-009 to REQ-014 | Plans | Must | F-11 |
| REQ-015 | Plans | Must | F-11, F-28 |
| REQ-016, REQ-017 | Media | Must | F-12 |
| REQ-018 | Media | Must | F-13 |
| REQ-019, REQ-020 | Media | Must | F-12 |
| REQ-021, REQ-022 | Media | Must | F-28 |
| REQ-023 | Media | Must | F-29 |
| REQ-024 | Media | Should | F-30 |
| REQ-025 | Media | Should | F-27 |
| REQ-026 | Media | Must | F-13 |
| REQ-027 | Media (video) | Won't (post-MVP) | Backlog |
| REQ-028 | Playlists | Must | F-14 |
| REQ-029 | Playlists | Must | F-15 |
| REQ-030 | Playlists | Must | F-15, F-16 |
| REQ-031, REQ-032 | Playlists | Must | F-15 |
| REQ-033 | Playlists | Must | F-15, F-16 |
| REQ-034 | Playlists | Could | F-15, F-16 |
| REQ-035 to REQ-037 | Validity | Must | F-17 |
| REQ-038, REQ-039, REQ-043 | Screens | Must | F-18 |
| REQ-040, REQ-041 | Screens | Must | F-19 |
| REQ-042 | Screens | Must | F-18, F-20 |
| REQ-044 | Player | Must | F-20, F-22 |
| REQ-045 | Player | Must | F-21 |
| REQ-046 | Player | Must | F-23 |
| REQ-047 to REQ-049 | Player | Must | F-24 |
| REQ-050 | Player | Must | F-25, F-26 |
| REQ-051 | Player | Must | F-22, F-26 |
| REQ-052 | Player | Must | F-22 |
| REQ-053 | API | Must | F-04, F-05, F-07 |
| REQ-054 | API | Must | F-05 |
| REQ-055 | Security | Must | F-20, F-31 |
| REQ-056 | Security | Should | F-31 |
| REQ-057 | Ops | Should | F-32 |
| REQ-058 | UX | Must | F-07, every UI feature |

Spec items kept for the **Public launch** gate, not the Demo MVP: single-use activation codes with expiry, account and data deletion (GDPR), terms of use and takedown process, idle Free account cleanup, CAPTCHA tuning, audit log for subscription and role changes.

## Decisions log

Open questions from the original plan. Answers are recorded where they are used: project-wide answers in `project-overview.md`, feature-specific ones in the feature file.

| # | Question | Status | Recorded in |
| --- | --- | --- | --- |
| Q1 | Real TV check: models, browser, network | Open until the spike | F-10 |
| Q2 | Hosting provider and server size | Size decided (4 GB min, 8 GB comfortable); provider open | Overview (Tech Stack), F-08 |
| Q3 | How is the tenant resolved from the token? | Decided: `sub` → our `membership` table | Overview (Features F), F-06 |
| Q4 | Date-only `validUntil` default | Decided: next day 00:00, exclusive | Overview (Features C), F-17 |
| Q5 | Offline caching scope | Decided | Overview (Features E), F-25 |
| Q6 | Position constraints | Decided: dense 0..n-1, unique | Overview (Features B, schema), F-15 |
| Q7 | Activation code collisions | Decided: secure random, retry 5 times | Overview (Features D), F-18 |
| Q8 | Role permissions | Decided | Overview (Features F), F-06 |
| Q9 | `createdBy`, `updatedAt` | Decided: in V1 | Overview (schema), F-03 |
| Q10 | Which media can be added to a playlist? | Decided: READY only | Overview (Features B), F-15 |
| Q11 | Setting the bar's 12-screen override | Decided: SQL runbook, no seed migration | Overview (Features G), F-11 |
| Q12 | Initial error codes | Decided; each feature adds its own | Overview (API Conventions), F-05 |
| Q13 | Admin UI languages | Decided: English only, strings in one place | Overview (UI/UX), F-07 |
| Q14 | Error tracking and uptime | Decided: Sentry free tier + uptime check | Overview (Production Standards), F-32 |

Not blocking the MVP: product name (use a codename), prices and per-tier limits, billing provider, VAT and legal entity, inviting users. Video upload validation and duration probing move with the post-MVP video feature.

## Architecture decisions

Nine ADRs are written in F-02 and kept in `docs/adr/` (the decision table is in F-02 until then). Background and alternatives: `Tech stack review.md`.

Cross-cutting work is planned as tasks in specific features, not assumed:

| Topic | Where |
| --- | --- |
| Environments (local Compose, CI Testcontainers, demo VPS); configuration from environment variables | F-03, F-04, F-08 |
| Error handling with Problem Details; request ID, JSON logs, masking of codes and tokens; `Clock` bean; pagination | F-05 |
| Module boundaries with Spring Modulith | F-05 (cycles resolved in F-14, F-18, F-29) |
| Tenant guard (ArchUnit) and the shared two-organization test fixture | F-06 |
| Entitlement-key rule (ArchUnit) | F-11 |
| Migrations: Flyway only, `ddl-auto=validate`; each feature adds its own | every feature with schema changes |
| Docs updated in the same pull request as the code | Definition of Done |

## Roadmap

Six milestones run in sequence, and each ends with something working on the demo environment. The dates assume about 25 hours a week and move whenever a milestone needs more time.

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

**Milestones and exit criteria** (a milestone is done only when its exit criteria are shown on the demo environment)

1. **M0 Walking skeleton** (target 23 Nov to 2 Dec, about 38 h): F-01 to F-10.
   - Exit: sign up, log in, see your organization from `GET /v1/admin/me` in the deployed admin UI. CI is green on main. Both spikes are written up.
   - Learn: Maven and Spring Boot setup, Flyway, Docker Compose, Testcontainers, GitHub Actions, Spring Modulith, OAuth2 resource server with JWT, Keycloak, a Linux VPS behind Caddy.
2. **M1 Upload and quotas** (target 3 to 8 Dec, about 22 h): F-11 to F-13.
   - Exit: upload 5 images at once to R2 from the demo site. Quota is enforced, including a parallel-upload test.
   - Learn: transaction boundaries, atomic SQL updates, concurrency tests, AWS SDK v2 and presigned URLs, validating files by content.
3. **M2 Playlists and validity** (target 9 to 15 Dec, about 23 h): F-14 to F-17.
   - Exit: build an ordered playlist with validity windows. A stale save returns 409 with a clear message in the UI.
   - Learn: JPA relationships, optimistic locking, Bean Validation, `java.time` and time zones, contract-first API design.
4. **M3 Screens and player** (target 16 to 24 Dec, about 34 h): F-18 to F-24.
   - Exit: pair a real bar TV with a code, assign a playlist to several screens at once, and see expired items disappear. Soft pilot on 1 or 2 screens, online only.
   - Learn: a second Spring Security filter chain, hashing tokens, rate limiting, HTTP caching with ETags, a small browser app.
5. **M4 Offline, media management, security** (target 25 Dec to 3 Jan, about 35 h): F-25 to F-31.
   - Exit: unplug the network and the player keeps playing. Rename, archive, replace and delete work with confirmation. Abandoned uploads are cleaned up. Rate limits and security headers are on.
   - Learn: service workers, scheduled jobs with `SKIP LOCKED`, side effects outside a transaction, CORS and security headers, dependency and image scanning.
6. **M5 Production-ready MVP** (target 4 to 9 Jan, about 20 h): F-32 to F-34.
   - Exit: the end-to-end suite is green, metrics, alerts and backups work, a restore has been tested, README and ADRs are published, and all screens at the bar run on the product.
   - Learn: Actuator and Micrometer, backup and restore, end-to-end tests in CI, release tagging.

**Order and flexibility.** Features run in ID order. F-27 to F-30 and F-32 have nothing depending on them before release, so they can slip without moving the date. If you want the full bar rollout sooner, F-30, F-27 and the metrics part of F-32 can follow the rollout, because none of them affects what plays on the screens.

## Post-MVP backlog

The Public launch gate comes first because self-service signup is already live after the MVP. After that, screen groups lead, as the spec says. Sizes are rough: S under 8 h, M 8 to 20 h, L over 20 h. Each item gets a feature file when it is planned.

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

Each business rule (numbering from the overview) and the features that implement and prove it. The proving tests are listed under Tests in each feature file.

| Rule | Statement (short) | Features |
| --- | --- | --- |
| BR-1 | Everything scoped to the caller's organization; others' data returns 404 | F-05, F-06, every API feature |
| BR-2 | validFrom before validUntil | F-03 (constraint), F-17 |
| BR-3 | Screen count within entitlement | F-11, F-18 |
| BR-4 | Delete cascades: media → items, playlist → unassign, screen → slot and token | F-29, F-14, F-18 |
| BR-5 | Orientation mismatch warns, never blocks | F-15, F-16, F-19 |
| BR-6 | No playable items behaves like an empty playlist | F-17, F-23 |
| BR-7 | Archived and expired items stay, greyed out, and are skipped | F-17, F-23, F-28 |
| BR-8 | Names unique per organization, case-insensitive | F-03 (index), F-12, F-14, F-18, F-28 |
| BR-9 | Atomic quota counters | F-11, F-12 |
| BR-10 | Edits take effect immediately | F-15, F-21 |
| BR-11 | Fit/contain; dark fallback | F-24 |
| BR-12 | Never switch off content or delete data on downgrade | F-11 |
| BR-13 | Archived media counts toward storage | F-11, F-28 |
| BR-14 | Stale playlist version returns 409 | F-15 |

## Risk register

The highest risk is the TV browsers, and F-10 tests a real TV in M0.

| # | Risk | Likelihood | Impact | Mitigation | Early warning |
| --- | --- | --- | --- | --- | --- |
| R1 | Schedule stretches over the holidays or while learning new tools | High | Low | Dates are targets; weekly review of actual against planned hours; the Definition of Done never drops | A milestone more than a week behind its target |
| R2 | TV browsers too limited, or they show screensavers or leave the page | Medium | High | F-10 in M0; kiosk device per screen as fallback | F-10 fails on service worker or fullscreen |
| R3 | Keycloak memory and operations load on a small VPS | Medium | Medium | Measure memory in F-08; container memory limit; server 4 GB minimum, 8 GB comfortable; managed provider as fallback | Over 70% memory used on the demo server |
| R4 | R2 presigned PUT behaves differently from MinIO | Low | High | F-09 against real R2 before F-12 | F-09 needs workarounds |
| R5 | Open signup turns the product into a free file host | Medium | Medium | Size caps, rate limits, file checks; a flag that switches signup off; launch gate before promotion | Storage growth from unknown accounts |
| R6 | Pilot feedback grows the scope | High | Medium | Feedback goes to the backlog unless it blocks playback | New Must items after 24 Dec |
| R7 | Browser storage on TVs too small for offline media | Medium | Medium | Measure in F-10; evict unreferenced files (F-26); FREE plan caps storage at 500 MB | Cache write errors in the player |
| R8 | Date-only expiry cuts a night event short | Medium | Medium | Next-day 00:00 default; time always editable; business-day-ends-at later | Bar staff report early disappearances |
| R9 | Reusable activation code is weaker than single-use pairing | Low | Medium | Rate limit, code shown only to admins, regenerate; single-use at the launch gate | Repeated failed pairing attempts |
| R10 | Free-tier storage cost grows with users | Low | Low | Per-plan quotas; idle account cleanup at the launch gate | R2 usage near the free allowance |

Charging customers needs legal and tax setup first (company status, VAT, terms). It is outside the MVP and tracked in the backlog.

## Working agreements

The Definition of Ready and the Definition of Done are in `docs/coding-standards.md`. The feature workflow is in `docs/ai-interaction.md`.

- **Weekly review (Sunday, 30 minutes):** compare actual and planned hours, check the order, and move the target dates if needed.
- **Track actual hours per feature** (in the feature file's Outcome) to recalibrate the estimates after M1.
- **Small pull requests:** one branch per feature, under about 400 changed lines where possible.
- **Milestone demo:** show the friend the result of each milestone on the demo environment; their feedback goes to the backlog (R6).
- **Decisions:** once an open question is answered, update the decisions log above and record the answer where it is used, the same day.
