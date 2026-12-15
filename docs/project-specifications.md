# Digital Signage CMS - Project Specifications

**Working title:** Digital Signage CMS, working name **Lumavo** since F-10. Based on the consolidated requirements (v1.0, 6 Nov 2026), reshaped into a project-spec layout. Undecided items are collected in the final section, Open Questions.

## Problem (Core Idea)

Businesses that run several screens (bars and restaurants, shops and stores, malls, any digital signage) keep their content scattered and hard to update:

- Menus, promotions and event slides moved between screens on flash drives
- Small changes (a price, a dish, a promotion) that require sending a file to a designer
- Past events and expired promotions that stay on screen long after they ended
- Many high, hard-to-reach TVs that cannot be updated one by one
- No single place to see what is playing where
- Locations with unreliable Wi-Fi, where a bright error screen or a blank TV is unacceptable

This creates wasted time, outdated content and inconsistent screens. The Digital Signage CMS provides ONE cloud-hosted hub to upload media, build playlists and assign them to many screens, with a lightweight browser player that runs on any TV, mini PC or Raspberry Pi.

**Origin:** a friend runs a night bar with 10+ screens, some showing menus and others slideshows of upcoming events. It inspired the product and is one example customer; the target is any business with digital screens.

**Testing:** during development the product is tested on the developer's home TV. A pilot at the friend's bar comes at a late stage, after the MVP.

**Goal:** a deployed, production-ready MVP, built as a real multi-tenant SaaS and usable as a portfolio project while job hunting. Estimated at about 178 hours (roughly 7 weeks at 25 hours a week), in 34 features run in order (`docs/features/`), with no hard deadline: the dates in `docs/Roadmap/Roadmap.md` are pacing targets, and scope is not cut. Two release gates: Demo MVP (live demo, verified on the home TV) and Public launch (what open signup needs).

## Users

- **Business Owner / Operator** (bar, restaurant, shop, store, mall): Needs to change what plays on which screen in minutes, without a designer and without walking to the TV.
- **Operator (staff / event or marketing manager):** Uploads event posters, menu images and promotions, arranges playlists, sets start and end dates so old events disappear on their own, adds and pairs screens.
- **Organization Admin:** Manages organization settings, the plan and (later) team members and billing. Often the same person as the owner in the MVP.
- **Screen Installer (operator at the TV):** Opens a short URL on the TV, types a code, and is done. Must work with a TV remote.
- **Multi-location Business (later)** (chains, malls): Many screens across sites, needs groups and bulk operations.

## Features

Here is the list of features for the Digital Signage CMS.

### A. Media Library

Media is an uploaded logical asset, independent of where it is used. Binary files live in object storage, metadata in PostgreSQL.

- Content types: **IMAGE** (JPEG, PNG) in the first version, **VIDEO** (MP4, H.264 + AAC) after images, **MENU** (structured content with templates) later
- Multi-file upload from the first version, each file with its own progress and a small concurrency limit
- Direct-to-storage upload with pre-signed URLs (initiate, upload, finalize)
- Editable display name (unique per organization, case-insensitive); original filename is preserved separately
- Replace file: uploading with an existing name offers an explicit replace; the Media ID and playlist references are kept, a new storage key is written and the old object is deleted afterwards
- Archive and restore: archived media stays in playlists greyed out, the player skips it
- Delete with confirmation listing affected playlists; removes its playlist items
- Expired or archived content is marked and suggested for cleanup, never removed automatically
- Identical files may be uploaded as separate records (no deduplication)
- Preview uses the original file (thumbnails deferred)

### B. Playlists and Items

A playlist defines **what** plays. A screen defines **where** it plays.

- Unique name per organization, mandatory orientation (LANDSCAPE or PORTRAIT)
- Zero or more ordered items; an empty playlist is valid
- Each item references one media record and has `position`, display duration (images; videos use natural duration), optional `validFrom` (inclusive) and `validUntil` (exclusive)
- The same media may appear several times in one or many playlists
- **Validity windows (expiry) are core value**: exact date and time, stored as UTC instants; date-only input in the organization time zone defaults to 00:00 that day (from) and 00:00 of the next day (until, exclusive), shown as "until end of day"
- Reorder by submitting the full ordered item list plus the playlist version (atomic, optimistic locking)
- Positions are dense (0 to n-1), rewritten by the server on every save, unique per playlist
- Only READY media can be added to a playlist
- Edits take effect immediately after saving (no draft or publish in the MVP)
- Duplicate playlist action (planned)
- Warning (never a block) when media orientation differs from playlist orientation

### C. Screens

A screen is a logical display identity, distinct from its content.

- Unique name per organization, mandatory orientation, immutable technical ID
- Activation code: 6 characters, globally unique, from a 32-character alphabet without look-alikes (no 0/O, 1/I), secure random; retried up to 5 times on a collision
- Zero or one assigned playlist; many screens may share a playlist
- Multi-select assignment: assign one playlist to many screens at once
- Pairing status shown in the admin UI (unpaired, paired, revoked)
- Regenerate code (revokes the current device token)
- Warning (never a block) when playlist orientation differs from screen orientation
- Rotation setting (0/90/180/270) for TVs mounted on their side whose browser can't rotate; the player turns its output
- Online status in the screen list ("Online", "Last seen 3 h ago", "Never"), from the player's polling
- Each screen counts against the plan quota; deleting a screen frees its slot and revokes its device token

### D. Player (Browser App)

A separate, deliberately lightweight React app opened on a TV, mini PC, tablet or Raspberry Pi.

- **Pairing:** open a short `/player` URL, type the activation code, receive a long-lived device token stored in the browser
- Fetches the assigned playlist with ETag conditional requests (304 when unchanged) plus the server time
- Computes a clock offset from the server time and evaluates validity windows locally (works with wrong TV clocks and offline)
- Fit/contain rendering: whole image visible, letterboxing instead of cropping
- Dark, low-brightness fallback when there is no playlist, the playlist is empty, or nothing is currently playable
- Draws the watermark when the plan requires it (not baked into files)
- Small bundle, conservative browser features, periodic self-reload (for example nightly) to avoid memory leaks
- Offline caching with a service worker is pulled earlier than first planned. Scope: app shell, the last playlist response and every media file it references; plays from cache when offline; unreferenced files are deleted. Without service worker support, the player still works online
- A playable item is: inside its window, not archived, and READY

### E. Authentication and Multi-tenancy

- Self-service signup with a Free plan; automatic, idempotent organization provisioning on first login. Self-registration stays off in production until the Public launch gate; until then the platform operator creates accounts (including a shared demo account)
- OAuth2 / OIDC with a standard provider; the backend is a stateless JWT resource server
- Admin UI uses Authorization Code flow with PKCE (no passwords or secrets in the UI)
- Roles: `ORG_ADMIN`, `OPERATOR`, `VIEWER`, enforced with method-level security. VIEWER is read-only (dormant until invitations); OPERATOR manages media, playlists, assignment, screens and pairing; ORG\_ADMIN also manages organization settings, the plan and later users (F-08 renamed EDITOR to OPERATOR)
- One organization per user in the MVP; tenant resolved from the verified `sub` claim through our `membership` table
- Shared database and schema; `organization_id` on every tenant-owned table
- Tenant is always taken from a verified token claim, never from request input
- Another tenant's resource looks like it does not exist (404)
- Two security contexts: **admin** (JWT) and **device** (device token with narrow rights: read own playlist and media; heartbeat later). The player never talks to the identity provider
- Inviting more users into an organization is deferred (see Open Questions)

### F. Other Features

- Quota enforcement (screens, storage, file sizes) in the service layer with atomic counters
- Orientation warnings instead of rejections
- Dark mode admin UI by default
- Confirmation dialogs for destructive actions
- Optimistic locking with clear conflict messages
- Abuse protection for open signup: email verification, rate limits, file-signature checks, size caps, CAPTCHA and brute-force protection, terms of use and takedown process
- Account and data deletion flow (GDPR) before public launch

### G. Future Features (outside MVP)

- **Screen groups** (first post-MVP item): group playlist, with the screen's own playlist taking priority
- **MENU content type and templates**: structured menu data turned into images, removing the designer step
- **AI assistant**: edits structured content (not finished image files) and shows a preview for approval before publishing; gated and usage-limited
- Scheduling and screen on/off schedules (screens should switch off outside opening hours)
- WebSocket notifications (notify only, REST stays the source of truth), heartbeats with player-reported state (basic online status is in the MVP)
- Thumbnails, video transcoding, CDN in front of storage, private media delivery
- Business-day-ends-at setting for night events
- Invitations and extra users
- Billing and payments
- Native TV apps (only if a browser player proves insufficient)

## Business Rules and Invariants

Each rule becomes a test. Numbering matches `project-overview.md` (BR-1 to BR-14 in the roadmap).

1. All reads and writes are scoped to the caller's organization. Another tenant's resource looks like it does not exist (404).
2. `validFrom` must be before `validUntil`.
3. Screen count cannot exceed the plan entitlement (unpaired screens count; deleting a screen frees its slot).
4. Deleting media removes its playlist items (after confirmation). Deleting a playlist unassigns its screens (they show the fallback). Deleting a screen frees its quota slot and revokes its token.
5. Orientation mismatches warn but never block.
6. A playlist with no currently playable items behaves like an empty one. Playable = inside its window, not archived, and READY.
7. Archived or expired items stay in playlists, greyed out; the player skips them. Expired is computed, not stored.
8. Names are unique per organization, compared case-insensitively.
9. Quota counters are updated atomically so parallel uploads cannot exceed the limit.
10. Playlist edits take effect immediately after saving.
11. The player uses fit/contain rendering. The fallback is a dark, low-brightness screen.
12. Never switch off content or delete data automatically on downgrade or non-payment; block new screens or uploads instead.
13. Archived media still counts toward the storage quota.
14. Concurrent playlist edits are detected with a version number (409 on a stale version).

## Data

This is a technology-neutral model. It is not set in stone:

**ORGANIZATION**

- id
- name
- defaultTimeZone
- subscription (relation)
- entitlement overrides (relation)

**MEMBERSHIP**

- externalUserId (identity provider user ID)
- organizationId
- role (ORG\_ADMIN | OPERATOR | VIEWER)
- *passwords and profiles stay in the identity provider*

**MEDIA**

- id
- organizationId
- name (editable, unique per organization)
- originalFilename
- contentType (IMAGE | VIDEO now, MENU later)
- mimeType
- fileSize (bytes)
- storageKey (`org/{orgId}/media/{uuid}`)
- width, height (orientation is derived, not stored)
- duration (video only)
- status (PENDING | READY | FAILED | ABANDONED | ARCHIVED)
- uploadExpiresAt (upload deadline, unrelated to content expiry)
- createdBy (identity provider user ID)
- createdAt, updatedAt
- Possible later field: thumbnail key

**PLAYLIST**

- id
- organizationId
- name (unique per organization)
- orientation (LANDSCAPE | PORTRAIT)
- version (optimistic locking)
- updatedAt

**PLAYLISTITEM**

- id
- playlistId
- mediaId
- position
- displayDuration (images only)
- validFrom (optional, inclusive, UTC)
- validUntil (optional, exclusive, UTC)

**SCREEN**

- id (immutable technical ID)
- organizationId
- name (unique per organization)
- orientation (LANDSCAPE | PORTRAIT)
- activationCode (globally unique, 6 characters)
- assignedPlaylistId (nullable)
- deviceTokenState (UNPAIRED | PAIRED | REVOKED)
- rotation (0 | 90 | 180 | 270 degrees the player turns its output; default 0)
- lastSeenAt (last player poll, written at most once a minute; drives the online status)
- updatedAt

**PLAN**

- id
- name
- maxScreens
- totalStorage
- maxImageSize
- maxVideoSize
- showWatermark
- AI quota (later)

**SUBSCRIPTION**

- organizationId
- planId
- status (ACTIVE | PAST\_DUE | CANCELED)
- period dates
- audit history of changes

**ENTITLEMENT OVERRIDE**

- organizationId
- key and value (for example maxScreens = 12 for a pilot customer)

**Relationships**

- Organization 1 - N Media, Playlist, Screen, Membership
- Playlist 1 - N PlaylistItem; PlaylistItem N - 1 Media
- Screen N - 0..1 Playlist (many screens can share one playlist)

**Left room for, not built:** screen groups, MENU content and templates, schedules, heartbeats.

## Tech Stack

- **Backend:** Java 25 (LTS), Spring Boot 4.2, Spring Web MVC with virtual threads, Spring Data JPA plus JdbcClient for set-based SQL, Validation, Spring Security (OAuth2 resource server), Maven
- One modular monolith, no microservices; module boundaries verified with Spring Modulith; storage and notification mechanisms sit behind clear interfaces
- API routes under `/v1/admin/**` (JWT) and `/v1/player/**` (device token)

**Database**

- PostgreSQL
- Flyway migrations
- IMPORTANT: NEVER change the database structure by hand or let the ORM auto-update the schema. All changes go through versioned Flyway migrations, run in dev and then in prod.

**Identity**

- Keycloak in Docker Compose (realm configuration exported as JSON and imported at startup), with a container memory limit; a managed provider is the fallback
- Keycloak Organizations is fully supported since Keycloak 26, but the tenant is resolved through our own `membership` table (verified `sub` claim → membership → organization). Revisit when invitations arrive

**Storage**

- S3-compatible API through the AWS SDK for Java v2 behind a `MediaStorage` interface
- Cloudflare R2 in production, MinIO locally and in CI (path-style access)
- Media is public by unguessable link for the MVP; private delivery is a later hardening step
- Storage credentials exist only on the backend, scoped to one bucket; bucket CORS allows PUT from the admin UI origin

**Frontend**

- React with TypeScript for the admin UI
- Separate lightweight player app (React + TypeScript, small bundle); switch to Preact if the real-TV check shows the bundle budget is missed
- Both apps built with Vite
- TypeScript types generated from the OpenAPI file

**API Conventions**

- Contract-first: OpenAPI written by hand before controllers, verified against the backend in CI
- Errors use RFC 9457 Problem Details with stable machine-readable codes and field-level validation errors. Initial codes: `VALIDATION_FAILED`, `NAME_ALREADY_EXISTS`, `QUOTA_EXCEEDED`, `UPLOAD_EXPIRED`, `INVALID_FILE`, `STALE_VERSION`; each slice adds its own
- Status codes: 400, 401, 403, 404 (also for another organization's resource), 409 (duplicate name, stale version), 413, 429
- Pagination with a maximum page size and stable default sort
- Idempotency for upload finalize and first-login organization provisioning

**Testing**

- JUnit 5, Mockito, spring-security-test
- Testcontainers (PostgreSQL, MinIO, a few with Keycloak)
- Spring Modulith module verification; ArchUnit for rules Modulith cannot express
- Every business rule above becomes a test

**Infrastructure**

- Docker Compose, GitHub, CI
- Hosting: one VPS with Docker Compose, 4 GB RAM minimum and 8 GB comfortable (Keycloak needs about 1.25 GB base memory). Provider and prices not yet verified.
- Reverse proxy: Caddy with automatic HTTPS
- Observability: Actuator, structured JSON logs, Sentry free tier for errors (verify limits), one external uptime check on `/actuator/health`
- Messaging: REST first; WebSocket later; RabbitMQ only for a justified asynchronous use case
- Kubernetes, Redis, Kafka and WebFlux only if a real problem appears

```mermaid
flowchart LR
  A[Admin UI - React] -->|JWT| B[CMS API - Spring Boot]
  K[Keycloak - OIDC] --- A
  B --- K
  B -->|SQL| C[(PostgreSQL)]
  B -->|presign / verify| D[(Object storage: R2 / MinIO)]
  A -->|PUT file directly| D
  P[Player - browser on TV] -->|device token, ETag polling| B
  P -->|public immutable URLs| D
```

### Upload Flow

1. **Initiate** - `POST /v1/admin/media/uploads` with filename, contentType, sizeBytes and optional name. The backend checks role, allowed type, plan size limit and name rules. In one transaction it reserves quota, inserts a PENDING Media row with a generated storage key and `uploadExpiresAt`, and returns a pre-signed PUT URL (about 15 minutes) bound to the key, Content-Type and Content-Length.
2. **Upload** - the browser PUTs directly to storage with exactly the signed headers; progress comes from XMLHttpRequest events.
3. **Finalize** - `POST /v1/admin/media/uploads/{mediaId}/complete`. The backend verifies the row, HEADs the object (size must match), checks the file signature (magic bytes), reads width and height and rejects absurd dimensions. On success the row becomes READY; on failure the object is deleted, the row becomes FAILED and the quota reservation is released. Finalize is idempotent.
4. **Cleanup job** (scheduled) - releases quota and deletes objects for PENDING uploads past their deadline (marked ABANDONED) and retries failed object deletions.

Public URLs are not returned until READY. Content is immutable per key, so long Cache-Control headers are safe. Verify presigned PUT behavior with a real-R2 smoke test early. Do not plan on presigned POST policies.

### Screen Pairing Flow

1. Admin creates a screen; the backend generates its activation code.
2. Operator opens the short `/player` URL on the TV and types the code.
3. Backend returns a long-lived device token; the player stores it in the browser.
4. The player uses the token from then on. Regenerating the code revokes the token. A second device entering the same code replaces the first (last pairing wins).
5. The pairing endpoint is rate-limited; the code is treated as a credential (never logged, shown only to admins).

## Monetization

A freemium system with plans as data (plan, subscription, entitlement override). One central `EntitlementService`; code checks entitlements, never plan names.

**Free:**

- 3 screens
- 500 MB storage
- Images up to 10 MB, videos up to 50 MB
- Watermark on
- All core features

**Paid tiers (fixed tiers by screen count):**

- 5 / 25 / 50 / 100 screens, then custom
- Higher storage and file limits per tier
- Watermark removed
- AI assistant (later, usage-limited)
- Prices and per-tier storage: see Open Questions

**Principles:**

- All core features are open to every tier; tiers differ by screens and storage
- The watermark is drawn by the player; the server sends `showWatermark` based on the plan
- Downgrade or non-payment never switches off content or deletes data; it only blocks new screens or uploads
- Manual overrides are possible (for example raise a pilot customer to 12 screens). They are set by the platform operator with a documented SQL runbook; an internal admin screen comes later
- Billing is out of scope for the MVP. The billing provider must sit behind an interface and update subscription status through webhooks later. Provider, VAT and legal entity are listed in Open Questions; consult an accountant before charging.

Setup the foundation for plans and entitlements from the start, but during development every organization can access everything.

## UI/UX

Detailed UI/UX (layouts, screens, components, visual style) will be described in a separate document. Only the high-level direction is fixed here:

- Dark mode by default, because many locations (bars, restaurants) are dim; light mode optional
- Simple enough for a non-technical operator to manage content in minutes
- English only in the MVP; UI strings kept in one place so Bulgarian can be added later
- Player: fullscreen, fit/contain, dark low-brightness fallback, no bright flashes

## Risks and Assumptions to Validate

- **TV capability:** customers will use many TV brands and models. Validate early on the developer's home TV (model, whether the built-in browser opens normal websites, Wi-Fi or Ethernet), and later on the pilot customer's TVs. Fallback hardware: streaming stick, mini PC or Raspberry Pi in kiosk mode (roughly 30-100 EUR per screen, unverified).
- Some smart TVs show screensavers or leave the browser after inactivity.
- Open signup with public media can become a free file host.
- Free-tier storage cost grows with users (R2 free allowance is shared, not per customer).
- Keycloak on a small server: memory and operations load.
- Price cliffs with fixed tiers (the 6th screen jumps to the 25 tier).
- Legal and tax basics before charging: company status, VAT, terms, privacy policy.
- A permanent reusable activation code is weaker than single-use pairing; revisit before public launch.
- Date-only expiry can cut a night event short when it runs past midnight; the end is stored as next day 00:00 (exclusive) and the time stays visible and editable.

## Notes for Claude Code

- Follow this document; where it conflicts with older notes, this one wins
- Discuss trade-offs before large changes; avoid overengineering
- Write tests for every business rule
- Never bypass migrations or touch the schema by hand
- Never take the tenant from request input; always from the verified token
- Keep storage behind the `MediaStorage` interface and billing behind its own interface

## Open Questions

- Product name
- Hosting provider (server size decided: 4 GB minimum, 8 GB comfortable; verify current prices)
- Prices, per-tier storage and file limits
- Billing provider, VAT and legal entity (consult an accountant before charging)
- Real TV check: models, whether the built-in browser opens normal websites, Wi-Fi or Ethernet (spike F-01 in M0)
- Inviting users into an organization
- Video upload validation and duration probing (with the post-MVP video feature)

Resolved with the roadmap defaults on 23 Nov 2026 (`docs/Roadmap/Roadmap.md`, Q3-Q14) and written into the sections above. Definition of Done: `docs/coding-standards.md`.
