# F-32 Observability and operations

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M5 Production-ready MVP |
| **Type** | Feature |
| **Priority** | Should (backups: Must) |
| **Estimate** | 7 h |
| **Depends on** | F-10 |
| **Unblocks** | F-34 |
| **Branch** | `feature/f-32-observability` |

## Goal

*As the person on call, I want to know when something breaks and be able to recover data, so that a bad day doesn't lose a customer's content.*

## Requirements

- **REQ-057** Health checks, structured logs with request ID, basic metrics, automated backups.

## Decisions that apply

- Sentry free tier and one uptime check on `/actuator/health`: overview, Production Standards (Observability).
- Health and metrics from Actuator and Micrometer, not custom endpoints.
- Backups: nightly `pg_dump` copied off the server (for example a separate R2 bucket); provider snapshots are only an extra. If F-10 chose managed PostgreSQL, use the provider's backups and point-in-time restore instead, and still test a restore once.
- The server is disposable: everything except the database can be rebuilt from Git (`infra/`), following the runbook started in F-10. The database is the critical part.

## Acceptance criteria

- Given the running API, then health, readiness and liveness endpoints respond, and metrics cover request rate and latency, upload failures, quota rejections and pairing attempts.
- Given a night passes, then a database backup is written to a separate bucket and kept for 14 days (proposed). A restore has been tested once and written down.
- Given an unhandled error, then it reaches error tracking. Given the API is down, an uptime check raises an alert.

## Tasks

- [ ] Actuator endpoints and custom metrics
- [ ] Nightly backup job and restore runbook
- [ ] Restore test: restore a backup into a fresh database once and confirm the app works on it
- [ ] Error tracking and uptime check
- [ ] Decide whether a log UI is needed on top of F-10's journald logs (30 days; Caddy access logs 30 days; Keycloak login events 6 months): self-hosted Grafana + Loki (~0.5–1 GB memory) or a hosted EU log service (needs a data processing agreement). See F-10 decision 14.
- [ ] Disk-space alert
- [ ] Extend `docs/runbooks/server-operations.md` (from F-10) with backup, restore and the recurring tasks below

## Server operations (recurring, after this feature)

| How often | Task |
| --- | --- |
| Automatic | OS security patches, certificate renewal (Caddy), deploys from `main` |
| Weekly | Check uptime, Sentry and the backup job status; check disk use (Docker images and logs) |
| Monthly | Update container images (PostgreSQL minor, Keycloak, Caddy); `docker system prune`; check RAM use |
| Every 3–6 months | Repeat the restore test; work through dependency-scan findings |
| Yearly or as needed | Major upgrades: PostgreSQL major (dump and restore or `pg_upgrade`), Keycloak major (realm migration), new Ubuntu LTS (prefer a fresh server) |
| On incidents | Reboot after kernel updates, restore from backup, rotate leaked secrets |

## Tests

Metric counters increase on upload failures, quota rejections and pairing attempts; one restore performed and documented; the disk-space alert fires when its threshold is crossed (test with a low threshold).

## Learning focus

Actuator and Micrometer, backup and restore, alerting.
