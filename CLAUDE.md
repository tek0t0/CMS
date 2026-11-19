    # CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Digital Signage CMS

Digital Signage CMS (working title, no product name yet): a cloud-hosted, multi-tenant SaaS for managing media on many screens. Users upload images, video, build playlists, and assign them to screens. Playlist items can have start and end dates, so expired events disappear on their own. A lightweight browser player on each TV, mini PC or Raspberry Pi shows the assigned playlist.

## Context Files
Read the following to get the full context of the project:

- @docs/project-overview.md
- @docs/coding-standards.md
- @docs/ai-interaction.md
- @docs/current-feature.md

## Repository Layout

Monorepo with one folder per deployable app. Each app has its own `CLAUDE.md` with its commands and rules.

```
api/          Spring Boot backend (see api/CLAUDE.md)
admin-ui/     React + TypeScript admin app        (not created yet)
player-ui/    lightweight React + TypeScript player (not created yet)
contracts/    hand-written openapi.yaml, source of truth for the API (not created yet)
infra/        docker-compose (PostgreSQL, MinIO, Keycloak) and Keycloak realm (not created yet)
docs/         project overview, specifications, ADRs (docs/adr/)
```

Rules that span apps:

- The API is contract-first: change `contracts/openapi.yaml` first, then the backend and the frontends, ideally in the same commit.
- Frontend and backend stay in separate top-level folders; nothing in one app imports code from another.
