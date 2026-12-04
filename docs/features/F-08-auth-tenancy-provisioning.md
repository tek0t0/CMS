# F-08 Authentication, tenancy and organization provisioning

| | |
| --- | --- |
| **Status** | Done |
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

- [x] Resource server configuration (issuer, audience, clock skew)
- [x] Tenant resolver: `sub` → membership → organization
- [x] Idempotent provisioning (insert on conflict, then read)
- [x] `GET /v1/admin/me`: contract first, then implementation (user, organization, role, plan)
- [x] Role matrix with `@PreAuthorize`
- [x] ArchUnit rule: tenant repository methods take `organizationId`
- [x] Two-organization test fixture, reused by every later feature

## Tests

401 without a token; 403 for a `VIEWER` on a write; cross-tenant 404 equals missing 404 (BR-1); parallel provisioning creates one organization; ArchUnit tenant rule passes.

## Learning focus

OAuth2 resource server with JWT, Keycloak, method security, idempotent inserts (`ON CONFLICT`), concurrency tests.

## Outcome

Done 2026-12-04 (PR #4). Mode switched from learning to implement at the developer's request. The API is a stateless JWT resource server: Keycloak proves who the caller is, our `membership` table decides the organization and the role, and the first call to `GET /v1/admin/me` provisions the organization.

**What was built**

- Resource server (Spring Security 7.2, Boot starter `spring-boot-starter-security-oauth2-resource-server`): issuer `signage` realm (local default; `KEYCLOAK_ISSUER_URI` required in `prod`), audience `signage-api` (audience mapper on the `admin-ui` client in `signage-realm.json`), default clock skew of 60 s. Keys are fetched lazily, so the app and the tests start without Keycloak.
- `security`: `SecurityConfiguration` (stateless, no CSRF; health public, `/v1/admin/me` any authenticated user, `/v1/admin/**` at least `VIEWER`, everything else denied until device tokens in F-20), `MembershipAuthoritiesConverter` (`sub` → membership → `ROLE_<role>`), role hierarchy `ORG_ADMIN > OPERATOR > VIEWER`, `@RequireOperator` / `@RequireOrgAdmin` (role matrix in their Javadoc), `CurrentTenant` (organization of the caller for every later service), `ProblemDetailsSecurityHandler` (401/403 from the filter chain go through `ApiExceptionHandler`, with the Bearer `WWW-Authenticate` header).
- `organization`: `GET /v1/admin/me` (user, organization, role, plan), `OrganizationService`, `OrganizationProvisioner` (JdbcClient, own transaction: organization, `ORG_ADMIN` membership with `ON CONFLICT (external_user_id) DO NOTHING`, default-plan subscription; the loser of a race rolls back and reads the winner), `email_verified` required (403 `EMAIL_NOT_VERIFIED`), organization name derived from the email.
- `plan`: `PlanService` (subscribe to the default plan inside the provisioning transaction; current plan), `signage.plans.default-plan-code=FREE`.
- `common`: codes `UNAUTHENTICATED`, `FORBIDDEN`, `EMAIL_NOT_VERIFIED` (contract first); `AccessDeniedException` → 403 instead of the catch-all 500; fix for Spring's built-in errors (unknown path, wrong method) that returned Problem Details without `code`.
- Migration `V2__rename_editor_role_to_operator.sql`.
- Tests: `MeIntegrationTests`, `ProvisioningConcurrencyIntegrationTests` (8 parallel first logins → one organization), `RoleMatrixIntegrationTests` (with a test-only `RoleProbeController`), `InvalidTokenIntegrationTests` (rejected token → 401, never logged), `CurrentTenantIntegrationTests`, `ArchitectureTests` + `TenantRepositoryRules` (with deliberately bad sample repositories in `archsamples.tenant`), `OrganizationServiceTests`, migration test for V2. Reusable: `TenantFixture` (two organizations, `as(user)` through the real authorities converter) and `ApiContract` (validator for the real contract). 46 tests.

**Decisions**

- Roles live in our database, not in Keycloak; a role change applies on the next request. Two indexed lookups per request (authorities converter and `CurrentTenant`), acceptable for now.
- Role model revised with the developer: `EDITOR` renamed to `OPERATOR`, which runs the screens day to day and now also owns screens and pairing (the person at the TV needs the activation code). `ORG_ADMIN` keeps account administration (organization name and time zone, plan, later users and billing). `VIEWER` stays dormant until invitations exist. Overview, specification and feature files updated; "operator" for the person running the platform is now "platform operator".
- No self-service plan selection: every new organization gets the default plan, and the plan never comes from the client (later from the billing provider).
- ArchUnit tenant rule for `media`, `playlist`, `screen`: repositories extend only `Repository<T, UUID>` (no inherited, unscoped `findById`/`findAll`), and every query method name contains `OrganizationId`. JdbcClient statements are not covered and need review.
- F-07's `@WebMvcTest` probe tests run without the security filters; `LoggingIntegrationTests` builds MockMvc with only `RequestIdFilter`.

**Acceptance criteria**

- First login provisions one organization, one `ORG_ADMIN` membership and one FREE subscription: `MeIntegrationTests`, and end to end against the local Keycloak.
- Parallel first calls create exactly one organization: `ProvisioningConcurrencyIntegrationTests`.
- Cross-tenant 404: **moved to F-12**, the first tenant resource (written into its Tests). F-08 proves that each user only sees their own organization through `/me` and delivers `CurrentTenant` and the fixture.
- `VIEWER` on a write → 403, no token → 401: `RoleMatrixIntegrationTests`.

**Verified end to end** (2026-12-04, local Keycloak, real signed token): no token 401 with a Bearer challenge; first login 200 `ORG_ADMIN`/`FREE`; second call same organization; tampered signature 401; token without the `signage-api` audience 401; no token in the log.

**Notes for later features**

- Spring Security 7 adds `resource_metadata` (RFC 9728) to the `WWW-Authenticate` challenge; assert with `startsWith("Bearer")`.
- `@WebMvcTest` slices pick up every `Converter` `@Component`; beans that need the database (like the authorities converter) are declared in a `@Configuration` instead.
- Keycloak must be recreated (`docker compose down`/`up`) to load realm changes such as the audience mapper.
- F-09: the admin UI calls `GET /v1/admin/me` right after login; `EMAIL_NOT_VERIFIED` needs a friendly screen.
- F-12: the first tenant repository must pass `ArchitectureTests`, and the cross-tenant 404 test uses `TenantFixture.createTwoOrganizations()`.
- F-18/F-20: screen and pairing endpoints use `@RequireOperator`.
