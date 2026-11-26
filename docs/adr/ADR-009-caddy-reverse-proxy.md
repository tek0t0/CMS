# ADR-009: Caddy as the reverse proxy with automatic HTTPS

| | |
| --- | --- |
| **Status** | Decided |
| **Date** | 2026-11-26 |
| **Related** | F-10 (demo server), ADR-003 (Keycloak) |

## Context

The demo and production server is one VPS running Docker Compose: API, admin UI, player, Keycloak and PostgreSQL. Several of these must be reachable over HTTPS on public hostnames, and certificates must renew on their own. One person operates the server, so the configuration should be short and hard to get wrong. The original spec did not name a proxy.

## Decision

- Caddy runs as a container in the Compose stack and is the only service exposed on ports 80 and 443.
- Caddy obtains and renews TLS certificates automatically (ACME) and routes to the API, admin UI, player and Keycloak.
- Security headers (HSTS and others) are set in the Caddyfile, kept in Git under `infra/caddy/`.
- Rate limiting stays in the application (in-memory, per instance), not in the proxy.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Nginx + certbot | Industry standard, but certificate renewal is a separate moving part and the config is longer |
| Traefik | Configures itself from Docker labels, but more concepts to learn for a static set of services |
| Cloud load balancer | Monthly cost and another provider for a single server |
| Spring Boot terminating TLS | Certificates per service, no routing for Keycloak and static UIs |

## Consequences

**Positive**

- HTTPS with automatic renewal and a short config file.
- One entry point for all services; internal services stay on the Docker network.

**Negative**

- Less common than Nginx in job listings and examples.
- Single point of failure on the single server (accepted with one VPS anyway).
- Certificate issuance needs ports 80/443 and DNS in place before the first start.

**Revisit when**

- Moving to more than one server or a platform with its own load balancer.
