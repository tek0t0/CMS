# F-27 Upload cleanup job

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M4 Offline, media management, security |
| **Type** | Feature (backend) |
| **Priority** | Should |
| **Estimate** | 4 h |
| **Depends on** | F-12 |
| **Unblocks** | F-29 |
| **Branch** | `feature/f-27-cleanup-job` |

## Goal

*As the operator of the platform, I want abandoned uploads and failed deletions cleaned up, so that quota and storage stay accurate.*

## Requirements

- **REQ-025** Cleanup job marks expired PENDING uploads ABANDONED, frees quota, retries failed deletes.

## Decisions that apply

- ADR-005: set-based SQL through JdbcClient; the job selects rows with `FOR UPDATE SKIP LOCKED`.
- Spring `@Scheduled` on one instance; add ShedLock only with several instances.
- Time comes from the injected `Clock`.
- This feature owns the object-deletion retry table. F-29 (media delete) and F-30 (replace) write into it.

## Acceptance criteria

- Given a PENDING upload past `uploadExpiresAt`, when the job runs (every 15 minutes), then it becomes ABANDONED, its quota is released and its object is deleted if it exists.
- Given a row in the deletion retry table, then the job retries the deletion until it succeeds, then removes the row.

## Tasks

- [ ] Migration: object-deletion retry table
- [ ] Small service to record a failed deletion (used by F-29, F-30)
- [ ] Scheduled job with `FOR UPDATE SKIP LOCKED` through JdbcClient, driven by the `Clock` bean

## Tests

Expired upload becomes ABANDONED and quota is released; a recorded failed deletion is retried and removed; fixed `Clock`, never real time.

## Learning focus

Scheduled jobs, `SKIP LOCKED`, testing time-dependent code.
