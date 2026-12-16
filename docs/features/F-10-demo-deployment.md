# F-10 Demo deployment

| | |
| --- | --- |
| **Status** | In progress |
| **Milestone** | M0 Walking skeleton |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 7 h |
| **Depends on** | F-06, F-09 |
| **Unblocks** | F-31, F-32; every feature checked on the demo |
| **Branch** | `feature/f-10-demo-deployment` |

## Goal

*As a portfolio reviewer, I want a live demo, so that I can try the product without installing it.*

## Decisions that apply

- Server size (4 GB minimum, 8 GB comfortable), Caddy, Keycloak memory limit: overview, Tech Stack. The hosting provider is still open.
- ADR-009 Caddy; ADR-003 Keycloak memory limit.
- R2: presigned URLs use the S3 API endpoint; public reads use a separate public base URL. Both come from configuration.
- Self-registration is **off** in production until the Public launch gate (open signup needs terms, takedown and abuse monitoring first). Accounts are created by the platform operator in Keycloak, with the email already marked verified and the password set by the platform operator: the developer's own, and one per person on request (decision 12: no shared demo account). Signup itself is built and tested locally and in CI.
- No email provider in production until the Public launch gate (no signup, no self-service password reset needed). Locally and in CI, Keycloak sends mail to Mailpit (F-05).
- One environment during the MVP: every merge to main deploys to it. There is no real customer before the MVP. The staging/production split (release-tag deploys, rollback) is planned before the first customer pilot (roadmap backlog item 1).
- Hosting candidate (price check, Nov 2026, ex VAT): **Hetzner CX33** (4 vCPU, 8 GB, 80 GB) at about €8.49 + €0.50 IPv4 a month, EU data centers. Contabo is cheaper (about €5.50–6.60 for 8 GB) but known for oversold CPU and slower disks; DigitalOcean and Linode are about $48 for 8 GB. Re-check prices and availability when the feature starts.
- Open: self-hosted PostgreSQL on the VPS vs managed PostgreSQL (for example Neon) for production. Managed takes over backups and point-in-time restore; self-hosted keeps everything on one box and shows ops skills. The player polls constantly, so a serverless database never scales to zero and the free tier likely isn't enough. Decide at the start of this feature. Development and CI stay on Docker Compose and Testcontainers either way.

## Acceptance criteria

- Given a merge to main, then images are built, pushed and deployed, and the health check is green within 10 minutes.
- Given any public hostname (`lumavo.app`, `admin.`, `tv.`, `auth.`), then it serves HTTPS with a valid certificate (decision 4: no `api.` hostname; `player.` became `tv.`).
- Given the deployed admin UI, then I can log in with an account created by the platform operator and see my organization (the M0 exit check).
- Given the production login page, then there is no "Register" link, and the registration endpoint is disabled.

## Tasks

- [x] Choose the hosting provider (check current prices): OVHcloud VPS-1 (decision 1)
- [ ] VPS, DNS, Caddy with automatic HTTPS; forwarded headers trusted by Keycloak (`KC_PROXY_HEADERS`) and Spring (`server.forward-headers-strategy`)
- [ ] Production compose file with a Keycloak memory limit; secrets from environment only
- [ ] Production realm with self-registration off; your account created in Keycloak (with 2FA); further accounts per person on request (runbook checklist)
- [ ] Admin UI in production (handover from F-09): add `admin-ui/.env.production` with `VITE_OIDC_AUTHORITY` (production realm URL) and `VITE_OIDC_CLIENT_ID` (public values only; without them the bundle stops at startup on purpose); the deploy builds `admin-ui` (`npm ci && npm run build`) and Caddy serves `dist/` as static files with an SPA fallback (`try_files {path} /index.html`, so `/screens` and F5 work); on the admin hostname Caddy also proxies `/v1/*` to the API, so the browser sees one origin and the API needs no CORS; the realm's `admin-ui` client gets the production redirect URI, post-logout redirect URI and web origin next to the localhost ones
- [ ] Deploy job on main
- [ ] R2 for production (decision 13): new bucket `lumavo-media` (EU jurisdiction) with the custom domain `media.lumavo.app` and r2.dev off; CORS allows PUT from `https://admin.lumavo.app` (headers `content-type`, `cache-control`) and GET from `https://tv.lumavo.app` (exposed header `ETag`); a test file loads over HTTPS. The bucket-scoped API token moves to F-12. See the F-03 Results.
- [x] Decide self-hosted vs managed PostgreSQL for production: self-hosted, one instance, databases `cms` and `keycloak` (decision 5)
- [ ] Server hardening: SSH keys only, no password or root login; firewall allows only 22, 80, 443; fail2ban
- [ ] Automatic OS security updates (`unattended-upgrades`)
- [ ] `.env` with production secrets on the server only, never committed, restrictive file permissions
- [ ] Operations runbook (`docs/runbooks/server-operations.md`), first version: how to rebuild the server from `infra/` (provision, harden, deploy). F-32 adds backup, restore and the recurring tasks.

Backups, the restore test, the disk-space alert and the recurring operations tasks are in F-32. Until then the demo database has no backups, which is acceptable while it holds only test data.

## Tests

Health check green after a deploy; HTTPS valid on every hostname; Keycloak memory measured on the server (warn above 70% of server memory); SSH password login and closed ports are refused from outside.

## Learning focus

Running a Linux VPS, Docker Compose in production, reverse proxy and TLS, deploying from CI.
