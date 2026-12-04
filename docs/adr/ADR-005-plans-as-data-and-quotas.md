# ADR-005: Plans as data, one `EntitlementService`, atomic quota counters with JdbcClient

| | |
| --- | --- |
| **Status** | Decided (counter mechanism: proposed until F-11) |
| **Date** | 2026-11-26 |
| **Related** | F-11 (plans and entitlements), F-15 (playlist items API), F-27 (upload cleanup job), business rules 3, 9, 12, 13 |

## Context

The product has a Free plan and several paid tiers that differ by screens, storage, file sizes and watermark. A pilot customer may need a one-off override (for example 12 screens). Prices and limits are still open and will change. Billing is out of scope for the MVP but must plug in later.

Quotas must hold under concurrency: two parallel uploads must not push an organization past its storage limit (business rule 9). On downgrade or non-payment nothing is switched off or deleted; only new screens and uploads are blocked (rule 12).

A few operations are set-based rather than entity-based: the quota counter, rewriting all items of a playlist, and the cleanup job that claims expired uploads. JPA is awkward for these.

## Decision

- Plans, subscriptions and per-organization entitlement overrides are rows in the database (`plan`, `subscription`, `entitlement_override`), not code.
- One `EntitlementService` resolves effective limits (override wins over plan). Code checks entitlement keys (`max_screens`, `total_storage_bytes`, `show_watermark`, ...), never plan codes. An ArchUnit rule enforces this.
- Storage quota is reserved with one atomic conditional update through JdbcClient, for example `UPDATE organization SET storage_used_bytes = storage_used_bytes + :size WHERE id = :org AND storage_used_bytes + :size <= :limit`; zero rows updated means `QUOTA_EXCEEDED`. Releases use the same counter. The `CHECK (storage_used_bytes >= 0)` constraint guards against double releases.
- JdbcClient is also used for the playlist item rewrite and the cleanup job (`FOR UPDATE SKIP LOCKED`). JPA stays for ordinary CRUD and `@Version` locking. After a JdbcClient update, entities already loaded in the same transaction are not trusted.
- Overrides are set by the platform operator through a documented SQL runbook until an internal admin screen exists.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Plans as an enum or constants in code | Every price or limit change needs a deploy; overrides become special cases in code |
| Check-then-insert quota (`SUM` then insert) | Race condition: parallel uploads both pass the check |
| Pessimistic lock on the organization row (`SELECT ... FOR UPDATE`) | Works, but serializes all writes of an organization and holds the lock across more code |
| JPA `@Version` on the organization for the counter | Parallel uploads fail with retries instead of simply succeeding while under the limit |
| jOOQ for set-based SQL | Type-safe, but a code generation step and a second paradigm for three statements |

## Consequences

**Positive**

- Limits and overrides change without a deploy; billing later only updates `subscription`.
- One conditional `UPDATE` is atomic and fast, with no explicit locks.
- Set-based SQL is visible and reviewable.

**Negative**

- Two persistence styles in one codebase; developers must know when the persistence context is stale.
- The counter is denormalized and can drift from the real sum of media sizes (bugs, failed cleanup). A reconciliation query or job may be needed later.
- The exact counter statements are proposed and get confirmed in F-11 with concurrency tests.

**Revisit when**

- Billing is introduced (provider webhooks update subscriptions).
- Counter drift is observed in production.
