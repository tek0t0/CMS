# F-08 Demo deployment

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M0 Walking skeleton |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 5 h |
| **Depends on** | F-04, F-07 |
| **Unblocks** | F-09, F-10, F-31, F-32 |
| **Branch** | `feature/f-08-demo-deployment` |

## Goal

*As a portfolio reviewer, I want a live demo, so that I can try the product without installing it.*

## Decisions that apply

- Server size (4 GB minimum, 8 GB comfortable), Caddy, Keycloak memory limit: overview, Tech Stack. The hosting provider is still open.
- ADR-009 Caddy; ADR-003 Keycloak memory limit.
- R2: presigned URLs use the S3 API endpoint; public reads use a separate public base URL. Both come from configuration.

## Acceptance criteria

- Given a merge to main, then images are built, pushed and deployed, and the health check is green within 10 minutes.
- Given any public hostname (admin, API, player, auth), then it serves HTTPS with a valid certificate.
- Given the deployed admin UI, then I can sign up, log in and see my organization (the M0 exit check).

## Tasks

- [ ] Choose the hosting provider (check current prices)
- [ ] VPS, DNS, Caddy with automatic HTTPS; forwarded headers trusted by Keycloak (`KC_PROXY_HEADERS`) and Spring (`server.forward-headers-strategy`)
- [ ] Production compose file with a Keycloak memory limit; secrets from environment only
- [ ] Deploy job on main
- [ ] R2 bucket, a token scoped to that bucket, CORS rule, public base URL

## Tests

Health check green after a deploy; HTTPS valid on every hostname; Keycloak memory measured on the server (warn above 70% of server memory).

## Learning focus

Running a Linux VPS, Docker Compose in production, reverse proxy and TLS, deploying from CI.
