# F-11 Plans, entitlements and quotas

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M1 Upload and quotas |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 8 h |
| **Depends on** | F-08, F-09 |
| **Unblocks** | F-12, F-18 |
| **Branch** | `feature/f-11-entitlements-quotas` |

## Goal

*As the product owner, I want limits to come from plan data and per-organization overrides, so that I can give a pilot customer 12 screens without a code change.*

*As an operator, I want uploads that would exceed my storage to fail cleanly, so that I am never left with half-saved files.*

## Requirements

- **REQ-009** Plans, subscriptions and entitlement overrides stored as data.
- **REQ-010** One `EntitlementService`; code checks entitlements, never plan names.
- **REQ-011** Quotas for screens, total storage, max image size, max video size.
- **REQ-012** Atomic quota counters; parallel uploads cannot exceed limits.
- **REQ-013** Manual per-organization overrides (for example 12 screens for a pilot customer).
- **REQ-014** Downgrade or non-payment never switches content off; only blocks new screens or uploads.
- **REQ-015** Archived media still counts toward storage.

## Business rules

- **BR-3** Screen count within the entitlement. **BR-9** Atomic quota counters. **BR-12** Never switch off content or delete data on downgrade. **BR-13** Archived media counts toward storage.

## Decisions that apply

- Plans as data, overrides via the SQL runbook, development flag: overview, Features G and Monetization.
- ADR-005: reserve storage with one conditional statement through JdbcClient:
  `UPDATE organization SET storage_used_bytes = storage_used_bytes + :size WHERE id = :org AND storage_used_bytes + :size <= :limit`.
  Zero rows updated means `QUOTA_EXCEEDED`. No locks needed. Screen quota: the same pattern, or a count under a row lock on the organization.
- After a JdbcClient update, don't trust JPA entities already loaded in the same transaction.

## Acceptance criteria

- Given a FREE organization with the override `max_screens = 12`, when any limit is checked, then the `EntitlementService` returns 12 screens and the FREE values for everything else.
- Given code that checks a limit, then it asks for an entitlement key, never a plan code (enforced by an ArchUnit rule).
- Given 10 MB of storage left, when two 8 MB reservations run in parallel, then exactly one succeeds and the other fails with `QUOTA_EXCEEDED`.
- Given an organization whose usage is above a newly lowered limit, then nothing is deleted or switched off, and only new screens and uploads are blocked.
- Given the Settings page, then it shows screens used and allowed, and storage used and allowed.

## Tasks

- [ ] `EntitlementService` with typed keys; override values parsed and validated
- [ ] Atomic storage reservation and release (conditional `UPDATE` with JdbcClient)
- [ ] Screen quota check, ready for the screen-create transaction (used by F-18)
- [ ] Development flag that lifts limits in the `local` profile only
- [ ] Usage block in `GET /v1/admin/me`; Settings page with usage bars
- [ ] SQL runbook for overrides
- [ ] ArchUnit rule: no code checks plan codes

## Tests

Overrides win over plan values; parallel reservation never exceeds the limit (BR-9); a lowered limit keeps all data (BR-12); screen limit (BR-3, end to end in F-18); archive keeps usage (BR-13, end to end in F-28).

## Learning focus

Transaction boundaries, atomic SQL updates with JdbcClient, concurrency tests.
