# F-32 Observability and operations

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M5 Production-ready MVP |
| **Type** | Feature |
| **Priority** | Should (backups: Must) |
| **Estimate** | 6 h |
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

## Acceptance criteria

- Given the running API, then health, readiness and liveness endpoints respond, and metrics cover request rate and latency, upload failures, quota rejections and pairing attempts.
- Given a night passes, then a database backup is written to a separate bucket and kept for 14 days (proposed). A restore has been tested once and written down.
- Given an unhandled error, then it reaches error tracking. Given the API is down, an uptime check raises an alert.

## Tasks

- [ ] Actuator endpoints and custom metrics
- [ ] Nightly backup job and restore runbook
- [ ] Error tracking and uptime check

## Tests

Metric counters increase on upload failures, quota rejections and pairing attempts; one restore performed and documented.

## Learning focus

Actuator and Micrometer, backup and restore, alerting.
