# ADR-002: Shared-schema multi-tenancy, tenant resolved through our membership table

| | |
| --- | --- |
| **Status** | Decided |
| **Date** | 2026-11-26 |
| **Related** | ADR-003 (identity), F-08 (auth, tenancy and provisioning), business rule 1 |

## Context

The product is a self-service SaaS with a Free plan, so it must hold many small organizations cheaply. Most tenants have a handful of screens and a few hundred MB of media. Running costs must fit one VPS.

Data of one organization must never be visible to another. Business rule 1 requires that another tenant's resource looks like it does not exist (404), not "forbidden" (403), so its existence does not leak.

The organization is created by our backend on the user's first login (idempotent provisioning). Keycloak 26 fully supports Keycloak Organizations, which can put membership into the token.

## Decision

- One PostgreSQL database and one schema for all tenants. Every tenant-owned table has `organization_id`, and every query filters by it.
- The tenant is always derived from the verified JWT: `sub` claim → `membership.external_user_id` → `organization_id`. It is never taken from a path, query parameter or body.
- Lookups by ID include the organization (`findByIdAndOrganizationId`), so a foreign ID returns "not found" and maps to 404.
- One organization per user in the MVP (`membership.external_user_id` is unique).
- Names are unique per organization (case-insensitive expression indexes); activation codes are globally unique.
- Storage keys are prefixed `org/{orgId}/...`.
- An ArchUnit rule checks that tenant repositories take `organizationId`. Row-level security in PostgreSQL is an optional later hardening.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Schema per tenant | Thousands of Free tenants mean thousands of schemas; Flyway migrations and connection handling get complex |
| Database per tenant | Strongest isolation, but far too expensive and heavy to operate for a Free plan |
| Keycloak Organizations as the source of membership | Our backend provisions the organization, so it would need extra admin-API calls and two copies kept in sync |
| Organization ID in a custom token claim | Requires a Keycloak mapper and still needs our table for roles and provisioning; the token could go stale after changes |
| PostgreSQL row-level security from the start | Extra session setup per request and harder debugging; the module boundaries (ADR-001) already funnel queries through one service |

## Consequences

**Positive**

- Cheapest model to run; one migration path for all tenants.
- Membership and role are in our own table, so provisioning, plans and later invitations are under our control.
- Org-prefixed storage keys make per-tenant export and GDPR deletion simple.

**Negative**

- Isolation depends on application code: one missing filter leaks data. Mitigation: repositories stay package-private behind the module service, the ArchUnit rule, and a cross-tenant 404 test for every endpoint (Definition of Done).
- Every authenticated request needs a membership lookup (cacheable per request; cheap with the unique index).
- A noisy tenant shares database resources with everyone else; quotas (ADR-005) limit the impact.

**Revisit when**

- Invitations and multiple organizations per user arrive (Keycloak Organizations may then own membership).
- A customer contract demands physical isolation.
