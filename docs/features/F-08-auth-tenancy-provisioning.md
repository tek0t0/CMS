# F-08 Authentication, tenancy and organization provisioning

| | |
| --- | --- |
| **Status** | In progress |
| **Milestone** | M0 Walking skeleton |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 7 h |
| **Depends on** | F-05, F-07 |
| **Unblocks** | F-09, F-11, F-14 |
| **Branch** | `feature/f-08-auth-tenancy` |

## Goal

*As a new business owner, I want to sign up and land in my own organization, so that I can start without contacting anyone.*

## Requirements

- **REQ-001** Self-service signup with the Free plan.
- **REQ-002** Organization created automatically and idempotently on first login.
- **REQ-004** Backend is a stateless JWT resource server.
- **REQ-005** Roles `ORG_ADMIN`, `OPERATOR` (renamed from `EDITOR` during this feature), `VIEWER` enforced with method-level security.
- **REQ-006** Every read and write scoped to the caller's organization; other tenants' data returns 404.
- **REQ-007** Tenant taken only from the verified token, never from request input.

## Business rules

- **BR-1** All reads and writes are scoped to the caller's organization.

## Decisions that apply

- Tenant resolution, role permissions, one organization per user: overview, Features F (Authentication and Organizations).
- ADR-002: shared schema, tenant resolved through `membership`.

## Acceptance criteria

- Given a first login with a verified email, when `GET /v1/admin/me` is called, then one organization, one `ORG_ADMIN` membership and one FREE subscription are created.
- Given two parallel first calls for the same user, then exactly one organization exists afterwards.
- Given a user of organization A, when they request any resource of organization B, then the response is 404.
- Given a `VIEWER`, when they call a write endpoint, then the response is 403. Without a token, it is 401.

## Tasks

- [ ] Resource server configuration (issuer, audience, clock skew)
- [ ] Tenant resolver: `sub` → membership → organization
- [ ] Idempotent provisioning (insert on conflict, then read)
- [ ] `GET /v1/admin/me`: contract first, then implementation (user, organization, role, plan)
- [ ] Role matrix with `@PreAuthorize`
- [ ] ArchUnit rule: tenant repository methods take `organizationId`
- [ ] Two-organization test fixture, reused by every later feature

## Tests

401 without a token; 403 for a `VIEWER` on a write; cross-tenant 404 equals missing 404 (BR-1); parallel provisioning creates one organization; ArchUnit tenant rule passes.

## Learning focus

OAuth2 resource server with JWT, Keycloak, method security, idempotent inserts (`ON CONFLICT`), concurrency tests.
