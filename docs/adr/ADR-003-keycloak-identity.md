# ADR-003: Keycloak for identity (OIDC)

| | |
| --- | --- |
| **Status** | Decided |
| **Date** | 2026-11-26 |
| **Related** | ADR-002 (tenancy), F-05 (local environment), F-08 (auth), F-10 (demo server) |

## Context

The product needs self-service signup, email verification, password reset, brute-force protection, and Authorization Code flow with PKCE for the admin UI. Writing these ourselves would take weeks and is easy to get wrong. The backend should be a stateless resource server that only validates tokens.

Everything runs on one VPS. Keycloak's own sizing guide puts its base memory at about 1.25 GB, which is the largest single item on that server. Keycloak is common in Java job listings, which matters for the portfolio goal.

Until the Public launch gate, self-registration is off in production; the platform operator creates accounts.

## Decision

- Self-hosted Keycloak in Docker Compose is the OIDC provider. The backend is a Spring Security OAuth2 resource server (stateless JWT, method-level role checks).
- The realm configuration is exported as JSON, kept in Git (`infra/keycloak/`) and imported at startup, so the realm is reproducible.
- The Keycloak container gets a memory limit. The server has 4 GB RAM minimum, 8 GB comfortable.
- Locally and in CI, Keycloak mail goes to Mailpit.
- The player never talks to Keycloak; it uses device tokens (a separate security context).
- Fallback: a managed OIDC provider. Because the backend relies only on standard OIDC and JWT validation, switching means configuration, not a rewrite.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Spring Authorization Server | Light and pure Spring, but signup, verification, reset and login UI are all ours to build |
| Managed OIDC (Auth0, Clerk, Cognito, Entra External ID) | No server to run, but free tiers and prices change, vendor lock-in, less to learn; kept as the fallback |
| Zitadel or Authentik | Lighter than Keycloak, but less common in Java job listings and fewer Spring examples |
| Own username/password tables | Security-critical code we would have to write and maintain; no reason to |

## Consequences

**Positive**

- Signup, verification, reset, brute-force protection and PKCE come for free.
- Standard OIDC keeps the backend provider-neutral.
- The realm lives in Git, so environments are reproducible.

**Negative**

- Keycloak is the heaviest component (memory, startup time) and drives the server size.
- Upgrades, realm configuration and backups are our job.
- Integration tests with Keycloak in Testcontainers are slow, so only a few tests use it; the rest use `spring-security-test` with mocked JWTs.

**Revisit when**

- Keycloak's memory or operations load hurts on the demo server (measure in F-10).
- Invitations arrive (see ADR-002 on Keycloak Organizations).
