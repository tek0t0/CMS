# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Lumavo (digital signage CMS)

Lumavo (working name for the product; technical identifiers such as the `signage` package, realm and database names stay generic): a cloud-hosted, multi-tenant SaaS for managing media on many screens. Users upload images, video, build playlists, and assign them to screens. Playlist items can have start and end dates, so expired events disappear on their own. A lightweight browser player on each TV, mini PC or Raspberry Pi shows the assigned playlist.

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
admin-ui/     React + TypeScript admin app        (see admin-ui/CLAUDE.md)
player-ui/    lightweight React + TypeScript player (not created yet)
contracts/    hand-written openapi.yaml (OpenAPI 3.0.3), source of truth for the API; lint: docker run --rm -v <repo>/contracts:/spec redocly/cli lint /spec/openapi.yaml
infra/        docker-compose (PostgreSQL, SeaweedFS, Keycloak, Mailpit), Keycloak realm, SeaweedFS access rules;
              prod/ (production stack, server setup and deploy scripts), caddy/ and keycloak/ Dockerfiles
              (server operations: docs/runbooks/server-operations.md)
docs/         project overview, specifications, ADRs (docs/adr/)
spikes/       throwaway test pages and experiments from spike features (e.g. spikes/tv-check/); not deployed apps
```

Rules that span apps:

- The API is contract-first: change `contracts/openapi.yaml` first, then the backend and the frontends, ideally in the same commit.
- Frontend and backend stay in separate top-level folders; nothing in one app imports code from another.

## Local Environment (`infra/`)

All dependencies run in Docker Compose. Run the commands from `infra/`. First time: copy `.env.example` to `.env` (local-only values; the SeaweedFS keys must match `seaweedfs/s3.json`).

```powershell
docker compose up -d --wait     # start everything; returns when all four services are healthy
docker compose ps               # status and health of each service
docker compose logs -f keycloak # follow one service's log
docker compose down             # remove containers; PostgreSQL and SeaweedFS data stay, Keycloak starts fresh
docker compose down -v          # factory reset: also wipes the PostgreSQL and SeaweedFS volumes
docker compose exec postgres psql -U <POSTGRES_USER> -d cms -c "select version, description from flyway_schema_history;"
```

| Service    | URL (host)                                  | Notes |
| ---------- | ------------------------------------------- | ----- |
| API        | `http://localhost:8080`                     | not in Compose; `.\mvnw.cmd spring-boot:run` in `api/` (profile `local`, reads `infra/.env`) |
| Admin UI   | `http://localhost:5173`                     | not in Compose; `npm run dev` in `admin-ui/`; proxies `/v1` to the API |
| PostgreSQL | `localhost:5432`, database `cms`            | data in volume `cms_postgres_data` |
| Keycloak   | `http://localhost:8180`                     | admin console `/admin` (bootstrap admin from `.env`); realm pages `/realms/signage/...` |
| Mailpit    | `http://localhost:8025` (SMTP on 1025)      | catches all mail, e.g. Keycloak's verification emails |
| SeaweedFS  | `http://localhost:8333` (S3 API)            | bucket `signage-media`, anonymous read only; filer UI on 8888 bypasses S3 access rules |

All ports are bound to `127.0.0.1`. Inside the Compose network, services reach each other by service name (Keycloak sends mail to `mailpit:1025`), never `localhost`.

- Keycloak runs `start-dev` with its built-in database and no volume: every `down`/`up` re-imports `keycloak/signage-realm.json`, and registered users are gone. Realm users log in on the realm pages; the bootstrap admin (`master` realm) only at `/admin`.
- To change the realm: configure it in the admin console, then Realm settings → Action → Partial export with **groups and roles** and **clients** on, check `"realm": "signage"`, save over `keycloak/signage-realm.json`, then `down`/`up` to prove the import.
- Applied Flyway migrations are immutable. If a migration changed after it ran locally, reset the database with `docker compose down -v`.
