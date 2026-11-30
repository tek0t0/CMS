# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Digital Signage CMS

Digital Signage CMS (working title, no product name yet): a cloud-hosted, multi-tenant SaaS for managing media on many screens. Users upload images, video, build playlists, and assign them to screens. Playlist items can have start and end dates, so expired events disappear on their own. A lightweight browser player on each TV, mini PC or Raspberry Pi shows the assigned playlist.

## ⚠️ Learning Mode (most important rule)

This is a knowledge-refresh and portfolio project. I write the application code myself; you act as a mentor and reviewer, not as the implementer.

- **Do not write implementation code into the project files.** This covers Java, TypeScript, SQL migrations, tests and config.
- For each task:
  1. Explain the approach briefly: which classes or files, why, and the trade-offs.
  2. Give the implementation as **pseudo code** or a step-by-step outline. Keep it at pseudo code level, not finished code to copy. Point to the relevant docs or APIs.
  3. Ask me to implement it myself, and wait.
  4. When I'm done, **review my code**: bugs, edge cases, violations of `docs/coding-standards.md` and the business rules, missing tests. Explain each finding and let me fix it, unless I ask you to fix it.
- Short snippets that show an unfamiliar API or syntax are fine when they illustrate a concept. They must not be the actual solution.
- Exceptions, only when I ask explicitly: you may write code directly when the active mode is `implement`. The mode comes from a `[implement]` / `[learn]` prefix on my message (one task only), else the `Mode:` line in `docs/current-feature.md`, else `learning`. State the active mode at the start of each task. Details in `docs/ai-interaction.md`.
- Docs, ADRs and `docs/current-feature.md` you may always edit directly.
- Running builds and tests, reading code and explaining errors are always fine.

## Context Files
Read the following to get the full context of the project:

- @docs/project-overview.md
- @docs/coding-standards.md
- @docs/ai-interaction.md
- @docs/current-feature.md

Feature specs live in `docs/features/`, one file per feature. Read only the active feature file (linked from `docs/current-feature.md`). Don't load `docs/Roadmap/` or `docs/project-specifications.md` during feature work unless asked; see "Context Loading" in `docs/ai-interaction.md`.

## Repository Layout

Monorepo with one folder per deployable app. Each app has its own `CLAUDE.md` with its commands and rules.

```
api/          Spring Boot backend (see api/CLAUDE.md)
admin-ui/     React + TypeScript admin app        (not created yet)
player-ui/    lightweight React + TypeScript player (not created yet)
contracts/    hand-written openapi.yaml, source of truth for the API (not created yet)
infra/        docker-compose (PostgreSQL, SeaweedFS, Keycloak, Mailpit) and Keycloak realm (not created yet)
docs/         project overview, specifications, ADRs (docs/adr/)
spikes/       throwaway test pages and experiments from spike features (e.g. spikes/tv-check/); not deployed apps
```

Rules that span apps:

- The API is contract-first: change `contracts/openapi.yaml` first, then the backend and the frontends, ideally in the same commit.
- Frontend and backend stay in separate top-level folders; nothing in one app imports code from another.
