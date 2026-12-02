# Architecture Decision Records

Each ADR records one decision: its context, the decision, the alternatives and the consequences. New ADRs copy [ADR-000-template.md](ADR-000-template.md). A decision is never edited away: a replaced ADR gets the status "Superseded by ADR-xxx".

| ADR | Decision | Status |
| --- | --- | --- |
| [ADR-001](ADR-001-modular-monolith.md) | Modular monolith on Java 25 and Spring Boot 4.2 | Decided |
| [ADR-002](ADR-002-shared-schema-multi-tenancy.md) | Shared-schema multi-tenancy, tenant resolved through our membership table | Decided |
| [ADR-003](ADR-003-keycloak-identity.md) | Keycloak for identity (OIDC) | Decided |
| [ADR-004](ADR-004-direct-to-storage-upload.md) | Direct-to-storage upload with presigned PUT, S3 API behind `MediaStorage` | Decided |
| [ADR-005](ADR-005-plans-as-data-and-quotas.md) | Plans as data, one `EntitlementService`, atomic quota counters with JdbcClient | Decided (counter mechanism: proposed) |
| [ADR-006](ADR-006-contract-first-openapi.md) | Contract-first OpenAPI with generated TypeScript types | Decided |
| [ADR-007](ADR-007-lightweight-player-app.md) | Player as a separate lightweight React app | Decided |
| [ADR-008](ADR-008-player-etag-and-server-time.md) | Player ETag from playlist content, server time from the HTTP `Date` header | Proposed |
| [ADR-009](ADR-009-caddy-reverse-proxy.md) | Caddy as the reverse proxy with automatic HTTPS | Decided |
| [ADR-010](ADR-010-seaweedfs-local-s3.md) | SeaweedFS as the local and CI S3 stand-in (replaces MinIO from ADR-004) | Decided |
