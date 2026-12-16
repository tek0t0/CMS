# Lumavo (Digital Signage CMS) - Project Overview

> A cloud-hosted platform for managing what plays on many screens, from one place.
>
> **Working name:** Lumavo (demo at `lumavo.app`; chosen in F-10, final brand still open). **Status:** early development, milestone M0 (walking skeleton). Local environment, CI, the API foundation with Keycloak login and organization provisioning, and the admin UI shell are built; the demo deployment (F-10) is next. Current progress: [docs/features/README.md](features/README.md).

**Legend:** items marked **Decided** come from the design discussions. Items marked **Proposed** are sensible production defaults that still need your confirmation. Items marked **Open** are listed again in [Open Questions](#-open-questions).

---

## 📋 Table of Contents

- [Problem Statement](#-problem-statement)
- [Target Users](#-target-users)
- [Goals and Non-Goals](#-goals-and-non-goals)
- [Features](#-features)
- [Business Rules](#-business-rules)
- [Data Architecture](#-data-architecture)
- [API Overview](#-api-overview)
- [Key Flows](#-key-flows)
- [Tech Stack](#-tech-stack)
- [Security and Multi-tenancy](#-security-and-multi-tenancy)
- [Monetization](#-monetization)
- [Production Standards](#-production-standards)
- [UI/UX Guidelines](#-uiux-guidelines)
- [Suggested Project Structure](#-suggested-project-structure)
- [Deferred Functionality](#-deferred-functionality)
- [Risks and Assumptions](#-risks-and-assumptions)
- [Open Questions](#-open-questions)

---

## 🎯 Problem Statement

Any business that runs digital screens has the same problem: bars and restaurants (menus, upcoming events), shops and stores (prices, promotions), malls (directories, tenant ads) and any other place with signage. The idea came from a friend's bar with 10+ high, hard-to-reach screens, some showing menus and others slideshows of upcoming events. That bar is one example customer, not the only target.

| Pain point                                   | Today                                          |
| -------------------------------------------- | ---------------------------------------------- |
| Moving content to screens                    | Flash drives, one TV at a time                 |
| Small change (a price, a dish, a promotion)  | File sent to a designer, then copied again     |
| Past events and expired promotions           | Forgotten, they stay on screen afterwards      |
| Knowing what plays where                     | Walk to the TV and look                        |
| Unreliable Wi-Fi at the location             | Blank or bright error screens                  |

**Testing plan:** during development the product is tested on the developer's home TV. A pilot at the friend's bar comes at a late stage, after the MVP.

**The Result:** wasted time, outdated content and inconsistent screens.

**The Solution:** ONE web hub to upload media, build playlists, set start and end dates, and assign playlists to many screens. A lightweight browser player on each TV (or mini PC, or Raspberry Pi) plays the content and keeps working when the network is bad.

---

## 👥 Target Users

| User Type                           | Primary Needs                                                           |
| ----------------------------------- | ----------------------------------------------------------------------- |
| **Business Owner / Operator** (bar, restaurant, shop, store, mall) | Change what plays on which screen in minutes, without a designer        |
| **Operator (staff)**                | Upload posters, menus and promotions, order playlists, set expiry dates, add and pair screens |
| **Organization Admin**              | Organization settings, plan and (later) team members and billing        |
| **Screen Installer (at the TV)**    | Open a short URL, type a short code, done. Must work with a TV remote   |
| **Multi-location Business (later)** (chains, malls) | Many screens across sites, screen groups, bulk operations               |
| **Portfolio Reviewer**              | Clean architecture, tests, CI, live demo, documentation                 |

---

## 🧭 Goals and Non-Goals

### Goals

- A deployed, production-ready MVP built as a **real multi-tenant SaaS** with self-service signup and a Free plan. Estimated at about 178 hours (roughly 7 weeks at 25 hours a week), in 34 features run in order (`docs/features/`). There is no hard deadline: the roadmap dates are pacing targets, scope is not cut, and dates move instead.
- Two release gates (see `docs/Roadmap/Roadmap.md`): the **Demo MVP**, a live demo verified on a real TV (the developer's home TV), and the **Public launch**, which adds what open signup needs (single-use activation codes, account and data deletion, legal pages, abuse monitoring).
- Production-grade engineering: tests for every business rule, CI, migrations, observability, security basics and a documented API contract.
- Reliability on bad networks as the main differentiator (offline caching, server-driven validity windows).
- A strong portfolio story: README with architecture diagrams, CI badge, live demo.

### Non-Goals (for the MVP)

- Billing and payments, advanced scheduling, native TV apps, live dashboards, third-party TV streams.
- Microservices, Kubernetes, Kafka, RabbitMQ, Redis, WebFlux (only if a real problem appears).

---

## ✨ Features

### A. Media Library

Media is an uploaded logical asset, independent of where it is used. The file lives in object storage, the metadata in PostgreSQL.

| Capability                  | Details                                                                                           | Status   |
| --------------------------- | ------------------------------------------------------------------------------------------------- | -------- |
| Image upload                | JPEG and PNG, validated by file signature (not extension)                                         | MVP      |
| Multi-file upload           | Each file has its own upload, small concurrency limit, per-file progress and retry                | MVP      |
| Direct-to-storage upload    | Pre-signed PUT URLs: initiate, upload, finalize                                                   | MVP      |
| Rename                      | Editable display name, unique per organization (case-insensitive); original filename is kept      | MVP      |
| Replace file                | Offered when an upload uses an existing name. Keeps Media ID and playlist references              | MVP      |
| Archive / restore           | Archived media stays in playlists, greyed out, skipped by the player                              | MVP      |
| Delete                      | Confirmation lists affected playlists; removes their playlist items                               | MVP      |
| Video (MP4, H.264 + AAC)    | After images; needs server-side probing for duration and dimensions                               | After MVP |
| MENU content type           | Structured menu data and templates turned into images                                             | Later    |

Notes:

- Identical files can be uploaded as separate records (no deduplication).
- Replacing a file writes a **new storage key**, then deletes the old object afterwards.
- Thumbnails are deferred; previews use the original file.

### B. Playlists

A playlist defines **what** plays. A screen defines **where** it plays.

- Unique name per organization, mandatory orientation (`LANDSCAPE` or `PORTRAIT`).
- Zero or more ordered items. An empty playlist is valid.
- Each item has a position, a display duration (images; videos use their natural duration), and an optional **validity window** (`validFrom` inclusive, `validUntil` exclusive).
- The same media can appear several times in one or many playlists.
- Reordering sends the **full ordered item list plus the playlist version** in one request (atomic, optimistic locking).
- Positions are dense (0 to n-1) and rewritten by the server on every save; `(playlist_id, position)` is unique.
- Only `READY` media can be added to a playlist. `PENDING` or `FAILED` media cannot.
- Edits take effect immediately after saving (no draft or publish in the MVP).
- Duplicate playlist action (planned).

### C. Expiry and Validity Windows (core value)

Past events stay on screen today. Validity windows fix this.

- Exact date and time, stored as UTC instants.
- Date-only input in the organization time zone: `validFrom` defaults to 00:00 that day; `validUntil` is stored as 00:00 of the **next** day (exclusive) and shown as "until end of day". So nothing is lost in the last minute, and the time stays visible and editable.
- The server defines what is valid. The player computes a **clock offset** from the server time, so it works with wrong TV clocks and offline.
- Expired is **computed, not stored**. Expired and archived items are marked and suggested for cleanup, never removed automatically.

### D. Screens and Pairing

- Unique name per organization, mandatory orientation, immutable technical ID.
- Activation code: 6 characters, globally unique, alphabet without look-alikes (no 0/O, 1/I). Generated from a 32-character alphabet with a secure random source; on a unique-constraint collision it is retried up to 5 times.
- At most one assigned playlist. Many screens may share the same playlist.
- **Multi-select assignment** (10+ screens): assign one playlist to many screens at once.
- Pairing status in the admin UI (unpaired, paired, revoked). Regenerating the code revokes the current device token.
- One physical device per screen record, last pairing wins. Every screen counts against the plan quota.
- **Rotation** (0, 90, 180 or 270 degrees, default 0): how much the player turns its output, for TVs mounted on their side whose browser can't rotate itself. `orientation` describes the content (landscape or portrait); `rotation` describes how the TV is mounted.
- **Online status:** each player poll updates the screen's `last_seen_at` (at most once a minute). The screen list shows "Online" (seen in the last 2 minutes), "Last seen 3 h ago" or "Never".

### E. Player (Browser App)

A separate, deliberately lightweight React app.

- Opens a short `/player` URL, asks for the activation code, stores a long-lived device token in the browser.
- Polls the playlist with **ETag** conditional requests (304 when unchanged).
- Fit/contain rendering: the whole image is visible, letterboxing instead of cropping.
- Dark, low-brightness fallback when there is nothing to play (no playlist, empty playlist, nothing currently playable).
- Draws the watermark when the plan requires it (not baked into files).
- Small bundle, conservative browser features, MP4 (H.264, AAC) only, periodic self-reload (for example nightly).
- Offline caching with a service worker, pulled earlier than first planned. Scope: the app shell, the last playlist response and every media file it references. When offline, it plays from the cache. Files no longer referenced are deleted. If the TV browser has no service worker support, the player still works online and keeps content in memory.

### F. Authentication and Organizations

- Self-service signup with a Free plan. Organization is created automatically and idempotently on first login.
- Until the Public launch gate, self-registration is **off in production**: signup is built and tested locally and in CI, and the platform operator creates accounts in Keycloak, one per person on request (reviewers, pilot customers; each gets their own organization, decided in F-10: no shared demo login). Switching it on is a realm setting, together with a production email provider. Locally and in CI, Keycloak mail goes to Mailpit.
- OAuth2 / OIDC with a standard provider. Backend is a stateless JWT resource server.
- Admin UI uses Authorization Code flow with PKCE.
- Roles: `ORG_ADMIN`, `OPERATOR`, `VIEWER` (decided in F-08: `EDITOR` was renamed to `OPERATOR` and took over screens and pairing). Inviting more users is deferred, so every signup is the `ORG_ADMIN` of their own organization.
  - `VIEWER`: read-only. Dormant in the MVP: nobody gets it until invitations exist; no viewer-specific UI work before then.
  - `OPERATOR`: runs the screens day to day: media, playlists, playlist assignment, screens (create, rename, orientation, rotation, delete) and pairing (see and regenerate activation codes). The person at the TV with the remote needs the code.
  - `ORG_ADMIN`: everything an operator can do, plus account administration: organization settings (name, time zone, because the time zone changes how every date-only validity window is read), plan and usage, and later users, roles and billing.
- One organization per user in the MVP (`membership.external_user_id` is unique).
- The tenant is resolved from the verified `sub` claim through our own `membership` table, not through Keycloak Organizations.

### G. Plans and Quotas

- Plans, subscriptions and per-organization entitlement overrides are data, not code.
- Limits: screens, total storage, max image size, max video size, watermark, AI quota (later).
- Quotas are enforced in the service layer with atomic counters.
- Overrides (for example 12 screens for a pilot customer) are set by the platform operator with a documented SQL runbook. An internal admin screen comes later.

### H. Future Features (outside MVP)

- 🧩 **Screen groups** (first post-MVP item): a group playlist, the screen's own playlist takes priority
- 🍽️ **MENU content and templates**: removes the designer step
- 🤖 **AI assistant**: edits structured content (not finished image files), shows a preview for approval before publishing
- 🌙 Screen on/off schedules and advanced scheduling
- 🔔 WebSocket notifications, heartbeats with player-reported state (basic online status is in the MVP)
- 🖼️ Thumbnails, video transcoding, CDN, private media delivery
- 👥 Invitations and extra users
- 💳 Billing

---

## 📏 Business Rules

Each rule becomes at least one automated test.

| #   | Rule                                                                                                                  |
| --- | --------------------------------------------------------------------------------------------------------------------- |
| 1   | All reads and writes are scoped to the caller's organization. Another tenant's resource looks like it does not exist (404). |
| 2   | `validFrom` must be before `validUntil`.                                                                              |
| 3   | Screen count cannot exceed the plan entitlement (unpaired screens count; deleting a screen frees its slot).           |
| 4   | Deleting media removes its playlist items (after confirmation). Deleting a playlist unassigns its screens (they show the fallback). Deleting a screen frees its quota slot and revokes its token. |
| 5   | Orientation mismatches (media vs playlist, playlist vs screen) warn but never block.                                  |
| 6   | A playlist with no currently playable items behaves like an empty one. Playable = inside its window, not archived, and `READY`. |
| 7   | Archived or expired items stay in playlists, greyed out. The player skips them.                                       |
| 8   | Names are unique per organization, compared case-insensitively.                                                       |
| 9   | Quota counters are updated atomically so parallel uploads cannot exceed the limit.                                    |
| 10  | Playlist edits take effect immediately after saving.                                                                  |
| 11  | The player uses fit/contain rendering. The fallback is a dark, low-brightness screen.                                 |
| 12  | Never switch off content or delete data automatically on downgrade or non-payment. Block new screens or uploads instead. |
| 13  | Archived media still counts toward the storage quota.                                                                 |
| 14  | Concurrent playlist edits are detected with a version number (409 on a stale version).                                |

---

## 🗄️ Data Architecture

### Entity Relationship Diagram

```mermaid
erDiagram
    ORGANIZATION ||--o{ MEMBERSHIP : has
    ORGANIZATION ||--o{ MEDIA : owns
    ORGANIZATION ||--o{ PLAYLIST : owns
    ORGANIZATION ||--o{ SCREEN : owns
    ORGANIZATION ||--o| SUBSCRIPTION : has
    ORGANIZATION ||--o{ ENTITLEMENT_OVERRIDE : has
    PLAN ||--o{ SUBSCRIPTION : defines
    PLAYLIST ||--o{ PLAYLIST_ITEM : contains
    MEDIA ||--o{ PLAYLIST_ITEM : used_in
    PLAYLIST |o--o{ SCREEN : assigned_to

    ORGANIZATION {
        uuid id PK
        string name
        string time_zone
        bigint storage_used_bytes
        datetime created_at
    }

    MEMBERSHIP {
        uuid id PK
        uuid organization_id FK
        string external_user_id
        enum role
    }

    MEDIA {
        uuid id PK
        uuid organization_id FK
        string name
        string original_filename
        enum content_type
        string mime_type
        bigint file_size
        string storage_key
        int width
        int height
        int duration_ms
        enum status
        datetime upload_expires_at
        string created_by
        datetime created_at
        datetime updated_at
    }

    PLAYLIST {
        uuid id PK
        uuid organization_id FK
        string name
        enum orientation
        bigint version
        datetime updated_at
    }

    PLAYLIST_ITEM {
        uuid id PK
        uuid playlist_id FK
        uuid media_id FK
        int position
        int display_duration_ms
        datetime valid_from
        datetime valid_until
    }

    SCREEN {
        uuid id PK
        uuid organization_id FK
        string name
        enum orientation
        string activation_code
        uuid playlist_id FK
        string device_token_hash
        enum pairing_state
        int rotation
        datetime last_seen_at
        datetime updated_at
    }

    PLAN {
        uuid id PK
        string code
        int max_screens
        bigint total_storage_bytes
        bigint max_image_bytes
        bigint max_video_bytes
        boolean show_watermark
    }

    SUBSCRIPTION {
        uuid id PK
        uuid organization_id FK
        uuid plan_id FK
        enum status
        datetime period_start
        datetime period_end
    }

    ENTITLEMENT_OVERRIDE {
        uuid id PK
        uuid organization_id FK
        string key
        string value
    }
```

### Enumerations

| Enum            | Values                                              |
| --------------- | --------------------------------------------------- |
| `orientation`   | `LANDSCAPE`, `PORTRAIT` (media orientation is derived from width and height, not stored) |
| `content_type`  | `IMAGE`, `VIDEO` (`MENU` later)                     |
| `media_status`  | `PENDING`, `READY`, `FAILED`, `ABANDONED`, `ARCHIVED` |
| `pairing_state` | `UNPAIRED`, `PAIRED`, `REVOKED`                     |
| `role`          | `ORG_ADMIN`, `OPERATOR`, `VIEWER` (V2 renamed `EDITOR`) |
| `sub_status`    | `ACTIVE`, `PAST_DUE`, `CANCELED`                    |

### PostgreSQL Schema Draft (Flyway `V1__init.sql`)

This was the starting point. Since F-05, `api/src/main/resources/db/migration/V1__init.sql` is the source of truth; it adds two FK indexes to this draft (`playlist_item (media_id)`, `screen (playlist_id)`), because PostgreSQL does not index foreign-key columns. `V2__rename_editor_role_to_operator.sql` (F-08) renames the role `EDITOR` to `OPERATOR` in `membership`.

```sql
-- V1__init.sql (draft)

CREATE TABLE organization (
  id                 uuid PRIMARY KEY,
  name               text        NOT NULL,
  time_zone          text        NOT NULL DEFAULT 'UTC',
  storage_used_bytes bigint      NOT NULL DEFAULT 0 CHECK (storage_used_bytes >= 0),
  created_at         timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE membership (
  id               uuid PRIMARY KEY,
  organization_id  uuid NOT NULL REFERENCES organization(id) ON DELETE CASCADE,
  external_user_id text NOT NULL,            -- Keycloak subject; no passwords stored here
  role             text NOT NULL CHECK (role IN ('ORG_ADMIN','EDITOR','VIEWER')),
  UNIQUE (external_user_id)                  -- one organization per user in the MVP
);

CREATE TABLE plan (
  id                  uuid PRIMARY KEY,
  code                text    NOT NULL UNIQUE,
  max_screens         int     NOT NULL,
  total_storage_bytes bigint  NOT NULL,
  max_image_bytes     bigint  NOT NULL,
  max_video_bytes     bigint  NOT NULL,
  show_watermark      boolean NOT NULL
);

CREATE TABLE subscription (
  id              uuid PRIMARY KEY,
  organization_id uuid NOT NULL UNIQUE REFERENCES organization(id) ON DELETE CASCADE,
  plan_id         uuid NOT NULL REFERENCES plan(id),
  status          text NOT NULL CHECK (status IN ('ACTIVE','PAST_DUE','CANCELED')),
  period_start    timestamptz,
  period_end      timestamptz
);

CREATE TABLE entitlement_override (
  id              uuid PRIMARY KEY,
  organization_id uuid NOT NULL REFERENCES organization(id) ON DELETE CASCADE,
  key             text NOT NULL,
  value           text NOT NULL,
  UNIQUE (organization_id, key)
);

CREATE TABLE media (
  id                uuid PRIMARY KEY,
  organization_id   uuid        NOT NULL REFERENCES organization(id) ON DELETE CASCADE,
  name              text        NOT NULL,
  original_filename text        NOT NULL,
  content_type      text        NOT NULL CHECK (content_type IN ('IMAGE','VIDEO')),
  mime_type         text        NOT NULL,
  file_size         bigint      NOT NULL CHECK (file_size > 0),
  storage_key       text        NOT NULL UNIQUE,   -- org/{orgId}/media/{uuid}
  width             int,
  height            int,
  duration_ms       int,
  status            text        NOT NULL CHECK (status IN ('PENDING','READY','FAILED','ABANDONED','ARCHIVED')),
  upload_expires_at timestamptz,
  created_by        text        NOT NULL,        -- Keycloak subject of the uploader
  created_at        timestamptz NOT NULL DEFAULT now(),
  updated_at        timestamptz NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX media_name_uq ON media (organization_id, lower(name));

CREATE TABLE playlist (
  id              uuid PRIMARY KEY,
  organization_id uuid   NOT NULL REFERENCES organization(id) ON DELETE CASCADE,
  name            text   NOT NULL,
  orientation     text   NOT NULL CHECK (orientation IN ('LANDSCAPE','PORTRAIT')),
  version         bigint NOT NULL DEFAULT 0,
  updated_at      timestamptz NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX playlist_name_uq ON playlist (organization_id, lower(name));

CREATE TABLE playlist_item (
  id                  uuid PRIMARY KEY,
  playlist_id         uuid NOT NULL REFERENCES playlist(id) ON DELETE CASCADE,
  media_id            uuid NOT NULL REFERENCES media(id),
  position            int  NOT NULL,
  display_duration_ms int,
  valid_from          timestamptz,
  valid_until         timestamptz,
  CHECK (valid_from IS NULL OR valid_until IS NULL OR valid_from < valid_until),
  CHECK (position >= 0),
  UNIQUE (playlist_id, position)            -- dense 0..n-1, rewritten on every save
);

CREATE TABLE screen (
  id                uuid PRIMARY KEY,
  organization_id   uuid NOT NULL REFERENCES organization(id) ON DELETE CASCADE,
  name              text NOT NULL,
  orientation       text NOT NULL CHECK (orientation IN ('LANDSCAPE','PORTRAIT')),
  activation_code   text NOT NULL UNIQUE,
  playlist_id       uuid REFERENCES playlist(id) ON DELETE SET NULL,
  device_token_hash text,                           -- store a hash, never the raw token
  pairing_state     text NOT NULL DEFAULT 'UNPAIRED'
                    CHECK (pairing_state IN ('UNPAIRED','PAIRED','REVOKED')),
  rotation          smallint NOT NULL DEFAULT 0
                    CHECK (rotation IN (0, 90, 180, 270)),   -- degrees the player turns its output
  last_seen_at      timestamptz,                              -- last player poll, written at most once a minute
  updated_at        timestamptz NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX screen_name_uq ON screen (organization_id, lower(name));
```

Notes on the draft:

- Every table that holds tenant data carries `organization_id`, and every query filters by it.
- `ON DELETE SET NULL` on `screen.playlist_id` implements "deleting a playlist unassigns its screens".
- Deleting media removes its playlist items explicitly in the service layer (inside one transaction), after the confirmation step.
- Positions are dense (0 to n-1) and unique per playlist; the server rewrites them on every `PUT .../items`. The unique constraint also serves as the index for reading items in order.
- `created_by` and `updated_at` are added now because they are cheap in V1 and a migration later. Thumbnails stay deferred.
- PostgreSQL row-level security is an optional later hardening.

### Plan Seed Data

| Plan code | Screens | Storage | Max image | Max video | Watermark | Price |
| --------- | :-----: | ------- | --------- | --------- | :-------: | ----- |
| `FREE`    |    3    | 500 MB  | 10 MB     | 50 MB     |    yes    | Free  |
| `TIER_5`  |    5    | Open    | Open      | Open      |    no     | Open  |
| `TIER_25` |   25    | Open    | Open      | Open      |    no     | Open  |
| `TIER_50` |   50    | Open    | Open      | Open      |    no     | Open  |
| `TIER_100`|   100   | Open    | Open      | Open      |    no     | Open  |
| `CUSTOM`  | manual  | manual  | manual    | manual    |  manual   | Quote |

Byte limits use binary units: 1 MB = 1024 × 1024 bytes (decided in F-05; matches the sizes Windows shows). Only `FREE` is seeded so far (`V1__init.sql`, fixed UUID); the other tiers are added when their values are decided.

---

## 🔌 API Overview

The API is **contract-first**: the OpenAPI file is written by hand before the controllers and is the source of truth. The list below is indicative.

### Conventions

| Topic         | Decision                                                                                                  |
| ------------- | --------------------------------------------------------------------------------------------------------- |
| Versioning    | `/v1` prefix                                                                                              |
| Two surfaces  | `/v1/admin/**` (JWT with organization and role) and `/v1/player/**` (device token, tiny cache-friendly responses) |
| Errors        | RFC 9457 Problem Details, stable machine-readable `code`, field-level validation errors. Initial codes: `VALIDATION_FAILED`, `NOT_FOUND`, `NAME_ALREADY_EXISTS`, `QUOTA_EXCEEDED`, `UPLOAD_EXPIRED`, `INVALID_FILE`, `STALE_VERSION`, `INTERNAL_ERROR`; each slice adds its own (contract first: the `ErrorCode` enum in `contracts/openapi.yaml`) |
| Status codes  | 400 invalid input, 401 unauthenticated, 403 not allowed, 404 not found or not in your organization, 409 conflict (duplicate name, stale version), 413 too large, 429 rate limited |
| Lists         | Pagination with a maximum page size and stable default sort                                               |
| Concurrency   | Optimistic locking with `version` on playlists                                                            |
| Idempotency   | Upload finalize and first-login organization provisioning                                                 |

### Admin Endpoints (indicative)

| Area          | Endpoint                                                | Purpose                                      |
| ------------- | ------------------------------------------------------- | -------------------------------------------- |
| Organization  | `GET /v1/admin/me`                                      | Current user, organization, role, plan; provisions the organization on first login |
| Media         | `POST /v1/admin/media/uploads`                          | Initiate upload (returns pre-signed PUT URL) |
| Media         | `POST /v1/admin/media/uploads/{mediaId}/complete`       | Finalize upload (idempotent)                 |
| Media         | `GET /v1/admin/media`, `GET .../{id}`                   | List and read                                |
| Media         | `PATCH /v1/admin/media/{id}`                            | Rename, archive, restore                     |
| Media         | `DELETE /v1/admin/media/{id}`                           | Delete (after explicit confirmation)         |
| Playlists     | `GET/POST /v1/admin/playlists`, `GET/PATCH/DELETE .../{id}` | CRUD                                     |
| Playlists     | `PUT /v1/admin/playlists/{id}/items`                    | Replace ordered item list, with `version`    |
| Screens       | `GET/POST /v1/admin/screens`, `GET/PATCH/DELETE .../{id}` | CRUD                                       |
| Screens       | `POST /v1/admin/screens/{id}/activation-code`           | Regenerate code (revokes the device token)   |
| Screens       | `POST /v1/admin/screens/assign-playlist`                | Bulk assignment: playlist plus many screen IDs |

### Player Endpoints (indicative)

| Endpoint                     | Auth         | Purpose                                                       |
| ---------------------------- | ------------ | ------------------------------------------------------------- |
| `POST /v1/player/pair`       | Code         | Exchange an activation code for a device token (rate-limited) |
| `GET /v1/player/playlist`    | Device token | Assigned playlist, server time, `showWatermark`; supports `ETag` / `If-None-Match` |

Media files are downloaded from public, immutable storage URLs (unguessable keys). The player never talks to the identity provider.

---

## 🔄 Key Flows

### Upload Flow

```mermaid
sequenceDiagram
    participant UI as Admin UI
    participant API as CMS API
    participant DB as PostgreSQL
    participant S3 as Object Storage (R2 / SeaweedFS)

    UI->>API: POST /media/uploads (filename, type, size, name?)
    API->>API: Check role, allowed type, size limit, name rules
    API->>DB: Reserve quota, insert Media (PENDING, storageKey, uploadExpiresAt)
    API-->>UI: Pre-signed PUT URL (~15 min)
    UI->>S3: PUT file (signed headers, progress via XHR)
    UI->>API: POST /media/uploads/{id}/complete
    API->>S3: HEAD object (size must match), read header
    API->>API: Check magic bytes, decode width and height
    alt valid
        API->>DB: Media READY, reservation becomes real usage
        API-->>UI: Media (public URL now available)
    else invalid
        API->>S3: Delete object
        API->>DB: Media FAILED, release reservation
        API-->>UI: Problem Details error
    end
```

Rules:

- Storage credentials exist only on the backend, scoped to one bucket.
- Public URLs are not returned until the media is `READY`.
- Content is immutable per key, so long `Cache-Control` headers are safe.
- The bucket needs a CORS rule allowing `PUT` from the admin UI origin with the `Content-Type` header.
- A scheduled **cleanup job** releases quota and deletes objects for `PENDING` uploads past `uploadExpiresAt` (marks them `ABANDONED`), and retries failed object deletions.
- Verify presigned PUT behavior with a real-R2 smoke test early. Do not plan on presigned POST policies. The local stand-in (SeaweedFS, ADR-010) needs path-style access.

### Screen Pairing Flow

```mermaid
sequenceDiagram
    participant Admin as Admin UI
    participant API as CMS API
    participant TV as Player on TV

    Admin->>API: Create screen
    API-->>Admin: Screen + activation code
    Note over TV: Operator opens short /player URL
    TV->>API: POST /player/pair (activation code)
    API-->>TV: Long-lived device token
    TV->>TV: Store token in browser
    loop Polling
        TV->>API: GET /player/playlist (token, If-None-Match)
        API-->>TV: 200 playlist + server time, or 304
    end
```

- Regenerating the code revokes the current token. A second device entering the same code replaces the first (last pairing wins).
- The pairing endpoint is rate-limited. The code is treated as a credential: never logged, shown only to admins.
- A permanent reusable code is weaker than single-use pairing. Single-use with expiry is a hardening item before public launch.

### Playback Evaluation (in the player)

1. Fetch the playlist and the server time. Compute `offset = serverTime - deviceTime`.
2. Keep only items where `now + offset` is inside the validity window, the media is not archived and is `READY`.
3. Play them in `position` order. Images use their display duration, videos their natural duration.
4. If nothing is playable, show the dark fallback.

---

## 🛠️ Tech Stack

### Architecture Diagram

```mermaid
flowchart LR
    A[Admin UI - React] -->|JWT| B[CMS API - Spring Boot]
    K[Keycloak - OIDC] --- A
    B --- K
    B -->|SQL| C[(PostgreSQL)]
    B -->|presign / verify| D[(Object storage: R2 / SeaweedFS)]
    A -->|PUT file directly| D
    P[Player - browser on TV] -->|device token, ETag polling| B
    P -->|public immutable URLs| D
```

### Technology Choices

| Category            | Technology                                                | Notes                                                            |
| ------------------- | --------------------------------------------------------- | ---------------------------------------------------------------- |
| **Backend**         | Java 25 (LTS), Spring Boot 4.2, Spring Web MVC, Validation | Modular monolith, no microservices; virtual threads switched on (`spring.threads.virtual.enabled=true`) |
| **Module boundaries** | Spring Modulith                                         | `ApplicationModules.verify()` in a test checks boundaries and cycles, and documents the modules |
| **Security**        | Spring Security (OAuth2 resource server)                  | Stateless JWT, method-level security                             |
| **Identity**        | Keycloak (Docker Compose)                                 | Realm config exported as JSON and imported at startup; container memory limit; managed provider is the fallback |
| **Database**        | PostgreSQL + Flyway                                       | Migrations only, never manual schema changes                     |
| **Persistence**     | Spring Data JPA (Hibernate) + JdbcClient                  | JPA for CRUD and `@Version` locking; JdbcClient for set-based SQL (quota counters, item reorder, cleanup job) |
| **Object storage**  | S3-compatible API via AWS SDK for Java v2                 | Behind a `MediaStorage` interface; R2 in production, SeaweedFS locally and in CI (ADR-010; MinIO images are no longer pullable) |
| **Frontend**        | React + TypeScript                                        | Admin UI and a separate lightweight player app                   |
| **API contract**    | OpenAPI (hand-written)                                    | Generates TypeScript types; verified against the backend in CI   |
| **Build**           | Maven                                                     |                                                                  |
| **Testing**         | JUnit 5, Mockito, spring-security-test, Testcontainers    | PostgreSQL, SeaweedFS, a few tests with Keycloak                 |
| **Infrastructure**  | Docker Compose, GitHub, GitHub Actions (CI)               | One VPS with Docker Compose (4 GB RAM minimum, 8 GB comfortable); provider is **Open** |
| **Reverse proxy**   | Caddy                                                     | Automatic HTTPS; routes to API, admin UI, player and Keycloak    |
| **Messaging**       | REST first                                                | WebSocket later as notification only; RabbitMQ only for a justified async use case |

### Important Development Notes

> ⚠️ **Database Migrations**
>
> **NEVER** change the database structure by hand or let the ORM auto-update the schema (`spring.jpa.hibernate.ddl-auto` must be `validate` or `none`).
>
> All changes go through versioned Flyway migrations, run in development first and then in production.

> ⚠️ **Tenant Isolation**
>
> The organization is **always** taken from the verified token claim, never from request input. Another tenant's resource must look like it does not exist (404).

> ⚠️ **Provider Neutrality**
>
> Storage and billing sit behind interfaces. Public URL base and S3 API endpoint both come from configuration (R2 presigned URLs use the S3 endpoint, public reads use a separate public base URL).

### Verify Before Relying On

- Cloudflare R2 free tier and limits (about 10 GB, 1M Class A, 10M Class B operations per month; shared, not per customer).
- Hosting prices for a 4-8 GB VPS. Keycloak needs about 1.25 GB base memory (Keycloak sizing guide); measure it on the demo server in week 1.

Verified (see `docs/Roadmap/Tech stack review.md`): Keycloak Organizations is fully supported since Keycloak 26. The tenant is still resolved through our own `membership` table (`sub` claim → membership → organization), because the backend provisions organizations itself; revisit when invitations arrive.

### Recommended Links

- [Spring Boot Documentation](https://docs.spring.io/spring-boot/)
- [Spring Security OAuth2 Resource Server](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/index.html)
- [Keycloak Documentation](https://www.keycloak.org/documentation)
- [Flyway Documentation](https://documentation.red-gate.com/flyway)
- [Testcontainers](https://testcontainers.com)
- [Cloudflare R2 Presigned URLs](https://developers.cloudflare.com/r2/api/s3/presigned-urls/)
- [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457)

---

## 🔐 Security and Multi-tenancy

### Tenancy Model (Decided)

- Shared database and schema, `organization_id` on every tenant-owned table.
- Names are unique per organization (case-insensitive). Activation codes are globally unique.
- Storage keys are prefixed `org/{orgId}/...`, which also makes per-tenant export and GDPR deletion simple.
- Tenant comes from a verified token claim. Roles (`ORG_ADMIN`, `OPERATOR`, `VIEWER`) are enforced with method-level security.

### Two Security Contexts

| Context | Credential                        | Rights                                                          |
| ------- | --------------------------------- | --------------------------------------------------------------- |
| Admin   | JWT from Keycloak (PKCE flow)     | Role-based access to the organization's resources               |
| Device  | Device token (stored hashed)      | Read own playlist and media; later heartbeat. Nothing else.     |

### Abuse Protection for Open Signup (Decided direction)

- Email verification, signup and upload rate limits.
- Content-type validation by file inspection (magic bytes), size caps, absurd dimensions rejected.
- CAPTCHA and brute-force protection in Keycloak.
- Terms of use with a takedown process.
- Clean-up policy for idle Free accounts, and an account and data deletion flow (GDPR, privacy policy) before public launch.

### Security Checklist (Proposed)

- [ ] HTTPS everywhere, HSTS, secure headers
- [ ] CORS limited to the admin UI origin
- [ ] Secrets only from environment or a secret store, never in the repository
- [ ] Rate limiting on pairing, signup and upload initiation
- [ ] Device tokens and activation codes never logged
- [ ] Dependency and container image scanning in CI
- [ ] Least-privilege storage credentials (one bucket)
- [ ] Audit log for subscription and role changes

---

## 💰 Monetization

### Pricing Model

Fixed tiers by screen count. All core features are open to every tier. Tiers differ by **screens and storage**, the watermark is removed on paid tiers, and the **AI assistant** (later) is the gated, usage-limited feature.

```mermaid
flowchart LR
    subgraph Free["Free"]
        F1["3 screens"]
        F2["500 MB storage"]
        F3["Images up to 10 MB"]
        F4["Videos up to 50 MB"]
        F5["Watermark on"]
    end

    subgraph Paid["Paid tiers (prices Open)"]
        P1["5 screens"]
        P2["25 screens"]
        P3["50 screens"]
        P4["100 screens"]
        P5["Custom"]
    end

    Free --> Paid
```

### Feature Comparison

| Feature                           |   Free    |        Paid        |
| --------------------------------- | :-------: | :----------------: |
| Screens                           |     3     | 5 / 25 / 50 / 100 / custom |
| Storage                           |  500 MB   |  Higher per tier (Open)    |
| Images and videos                 |    yes    |        yes         |
| Playlists, expiry, bulk assign    |    yes    |        yes         |
| Watermark on player               |    yes    |   removed          |
| AI assistant                      |    no     |  later, usage-limited |
| Manual overrides per organization |     -     |   yes (for example 12 screens for a pilot customer) |

### Principles

- **Plans as data:** plan, subscription, entitlement override. One central `EntitlementService`; code checks entitlements, never plan names.
- **Watermark** is drawn by the player; the server sends `showWatermark` based on the plan.
- **Never punish on downgrade or non-payment:** content keeps playing and data is kept; only new screens or uploads are blocked.
- **Billing is out of scope for the MVP.** The billing provider must sit behind an interface and update subscription status through webhooks later. Provider, VAT and legal entity are **Open**. Consult an accountant before charging.
- Watch for price cliffs: with fixed tiers, the 6th screen jumps to the 25-screen tier, so the first paid price must be deliberate.

> **Development Note:** during development, every organization can access all features. Gating through entitlements is built from the start.

---

## 🏭 Production Standards

The project is a portfolio piece, but it should meet production standards. Items below are **Proposed** unless stated.

### Testing

- Every business rule above has a test (**Decided**).
- Unit tests (JUnit 5, Mockito) for services and rules.
- Integration tests with Testcontainers (PostgreSQL, SeaweedFS, a few with Keycloak).
- Security tests with `spring-security-test`: tenant isolation (cross-tenant access returns 404), role enforcement, device-token scope.
- API contract tests: OpenAPI file verified against the backend in CI (**Decided**).
- A small number of end-to-end tests: upload, playlist, pairing, player fetch.
- Concurrency tests for quota counters and playlist versioning.
- Architecture tests: Spring Modulith verifies module boundaries; ArchUnit covers rules Modulith cannot express (tenant repositories, entitlement keys instead of plan codes).

### CI/CD (GitHub Actions)

- On every pull request: build, unit and integration tests, OpenAPI verification, linting, dependency scan.
- On main: build and push container images, deploy to the demo environment.
- Status badge and test report in the README.

### Observability

- Spring Boot Actuator: health, readiness and liveness endpoints, metrics.
- Structured JSON logs with a request ID. No secrets or activation codes in logs.
- Basic metrics: request rate and latency, upload failures, quota rejections, pairing attempts.
- Error tracking with the Sentry free tier (verify current limits) and one external uptime check on `/actuator/health`.

### Reliability and Operations

- Configuration through environment variables (12-factor); separate local, CI and production profiles.
- Automated PostgreSQL backups and a tested restore procedure.
- Scheduled cleanup job for abandoned uploads and failed object deletions.
- Graceful handling of partial failures: database changes are transactional, object-storage deletion is not, so it is retried by the cleanup job.
- Database transactions around quota reservation and finalize; idempotent finalize.

### Data and Compliance

- Privacy policy, terms of use, account and data deletion flow, per-tenant export (storage keys are org-prefixed).
- Data retention policy for idle Free accounts.
- Log retention (decided in F-10): container and Caddy access logs 30 days, Keycloak login events 6 months; IP addresses are personal data, logged on legitimate interest (security). The privacy policy and the record of processing must state these periods.
- Legal and tax basics before charging: company or sole-trader status, VAT.
- The deletion flow, legal pages, idle-account cleanup, single-use activation codes and an audit log for subscription and role changes belong to the **Public launch** gate, not the Demo MVP.

### Documentation

- README with architecture diagrams, run instructions, live demo link, CI badge.
- ADRs for the main decisions (tenancy, auth, storage, upload mechanism, entitlements).
- `CLAUDE.md` with commands and architecture rules; Definition of Ready and Done in `docs/coding-standards.md`.
- OpenAPI file published (for example Swagger UI) for reviewers.

---

## 🎨 UI/UX Guidelines

Detailed UI/UX (screens, layouts, components, visual style) will be described in a separate document. This section only fixes the direction.

### Design Principles

- **Operator-friendly:** a non-technical business owner (bar, shop, store) manages content in minutes.
- **English only** in the MVP. UI strings are kept in one place so Bulgarian can be added later.
- **Dark mode by default** (many locations, such as bars and restaurants, are dim), light mode optional.
- **Warnings, not walls:** orientation mismatches warn but never block.
- **Confirm destructive actions** and list what will be affected.
- **Clear status badges:** `READY`, `PENDING`, `FAILED`, `ARCHIVED`, expired, paired, unpaired.

### Admin Areas

| Area       | Purpose                                                                  |
| ---------- | ------------------------------------------------------------------------ |
| Media      | Library with previews, multi-file upload, replace, archive, delete       |
| Playlists  | Ordered items, durations, validity windows, greyed-out expired items     |
| Screens    | List with orientation, playlist, pairing status; multi-select assignment |
| Settings   | Organization, time zone, plan and usage                                  |

### Player

- Fullscreen, no chrome, fit/contain with black margins.
- Pairing screen: large, high-contrast, readable from a distance, usable with a TV remote.
- Dark, low-brightness fallback; no bright flashes.
- Small watermark on the Free plan.

### Responsive Behavior

| Viewport            | Admin UI                          |
| ------------------- | --------------------------------- |
| Desktop (≥1024px)   | Sidebar + main content            |
| Tablet / mobile     | Drawer navigation, usable for quick edits |

The player must work from small TV browsers to full desktop browsers.

---

## 📁 Suggested Project Structure

This is a **Proposed** layout for a modular monolith with a monorepo.

```
CMS/
├── api/                          # Spring Boot application
│   ├── src/main/java/<base>/
│   │   ├── organization/         # organizations, memberships, provisioning
│   │   ├── media/                # media, upload flow (uses storage)
│   │   ├── playlist/             # playlists, items, validity rules
│   │   ├── screen/               # screens, pairing, assignment
│   │   ├── plan/                 # plans, subscriptions, EntitlementService
│   │   ├── player/               # player-facing API (device token)
│   │   ├── security/             # JWT, device token, tenant context
│   │   ├── storage/              # MediaStorage interface + S3 implementation
│   │   └── common/               # errors (Problem Details), time, pagination
│   ├── src/main/resources/
│   │   └── db/migration/         # Flyway migrations
│   └── src/test/
├── admin-ui/                     # React + TypeScript admin app
├── player-ui/                    # lightweight React + TypeScript player
├── contracts/
│   └── openapi.yaml              # hand-written API contract
├── infra/
│   ├── docker-compose.yaml       # PostgreSQL, SeaweedFS, Keycloak, Mailpit, API, Caddy
│   ├── caddy/                    # Caddyfile
│   └── keycloak/                 # exported realm JSON
├── docs/
│   ├── adr/                      # architecture decision records
│   ├── Roadmap/                  # development plan, tech stack review
│   ├── features/                 # one spec file per feature, in execution order
│   ├── project-overview.md
│   └── project-specifications.md
├── .github/workflows/            # CI
├── CLAUDE.md
└── README.md
```

Each module exposes a small public interface and keeps its internals package-private, so the monolith can evolve without leaking dependencies.

---

## ⏳ Deferred Functionality

Billing and payments; paid-plan upgrade screens; advanced scheduling and screen on/off schedules; screen groups (first post-MVP item); MENU content type and templates; AI assistant; WebSocket push and heartbeats with player-reported state; thumbnails and video transcoding; CDN in front of storage; private media delivery; business-day-ends-at setting for night events; invitations and extra users; native TV apps; RabbitMQ; Kubernetes, Redis, Kafka; checksum deduplication and full version history.

---

## ⚠️ Risks and Assumptions

| #   | Risk / assumption                                                                                      | Mitigation                                                            |
| --- | ------------------------------------------------------------------------------------------------------ | --------------------------------------------------------------------- |
| 1   | **TV browsers may be too limited** or may leave the page / show screensavers. Checked on the home TV (F-01): a Sony Bravia on Android TV 12 runs the player in a capable browser app (Signital Player Browser; BrowseHere fails on video), but **nothing autostarts after a power cut** | Name a tested browser app per platform; solve autostart before the pilot (start-on-boot browser such as Fully Kiosk Browser, or an autostart app); fallback hardware is a streaming stick, mini PC or Raspberry Pi in kiosk mode (roughly 30-100 EUR per screen, unverified) |
| 2   | Open signup with public media can become a free file host                                              | Signup and upload limits, size caps, takedown process; private delivery is the escalation |
| 3   | Free-tier storage cost grows with users (R2 free allowance is shared, not per customer)                 | Storage quota per plan, clean-up policy for idle accounts             |
| 4   | Keycloak on a small server: memory and operations load                                                  | Container memory limit; server with 4 GB minimum (8 GB comfortable); managed provider as fallback |
| 5   | Price cliffs with fixed tiers                                                                           | Choose the first paid price deliberately                              |
| 6   | Legal and tax basics before charging                                                                    | Accountant, terms, privacy policy                                     |
| 7   | A permanent reusable activation code is weaker than single-use pairing                                  | Single-use with expiry before public launch                           |
| 8   | Date-only expiry can cut a night event short (the event runs past midnight)                             | Date-only end stored as next day 00:00 (exclusive); time stays visible and editable; business-day-ends-at setting later |
| 9   | Unreliable Wi-Fi at the location                                                                        | Offline caching, server-driven validity with client clock offset      |

---

## ❓ Open Questions

- Final product name (working name Lumavo since F-10; brand checks in `docs/features/F-10-demo-deployment.md`)
- Hosting provider (server size decided: 4 GB minimum, 8 GB comfortable; verify current prices)
- Prices, per-tier storage and file limits
- Billing provider, VAT and legal entity
- Autostart of the player after a power cut on Android TV (F-01 found none in the tested browsers); must be solved before the customer pilot
- Inviting users into an organization
- Video upload validation and duration probing (with the post-MVP video feature)

Resolved with the roadmap defaults (23 Nov 2026, see `docs/Roadmap/Roadmap.md`, Q3-Q14): tenant resolution, date-only `validUntil`, offline caching scope, positions, activation-code collisions, role permissions, `createdBy`/`updatedAt`, READY-only playlist media, override runbook, initial error codes, English-only UI, error tracking and uptime. Definition of Done: see `docs/coding-standards.md`.

---

_Last updated: December 2026_
