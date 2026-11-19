# Current Feature

Update this file when you start or finish a slice.

## Now

**Project setup / restructuring** (done)

- Monorepo layout: `api/`, `docs/`; other app folders are created when their first slice starts.
- Backend skeleton: Spring Boot, Java 21, Maven wrapper, Actuator health (`/actuator/health`).

## Next (suggested order)

1. `infra/docker-compose.yml` with PostgreSQL; add Flyway + Spring Data JPA to `api/` and the first migration (`V1__init.sql`).
2. `contracts/openapi.yaml` skeleton with Problem Details error model.
3. Keycloak + resource server security, `GET /v1/admin/me` with organization provisioning.

## Notes

- Open decision: rename backend artifact/package (`CMS-BE`, `org.sto.cmsbe`) or keep as is.
