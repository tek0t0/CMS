# Current Feature

Update this file when you start or finish a slice. `Mode:` is `learning` (developer implements, assistant reviews) or `implement` (assistant writes the code); see `docs/ai-interaction.md`.

## Now

_No slice in progress._

Mode: learning

## Next (suggested order)

1. `infra/docker-compose.yml` with PostgreSQL; add Flyway + Spring Data JPA to `api/` and the first migration (`V1__init.sql`).
2. `contracts/openapi.yaml` skeleton with Problem Details error model.
3. Keycloak + resource server security, `GET /v1/admin/me` with organization provisioning.

## Notes

- Open decision: rename backend artifact/package (`CMS-BE`, `org.sto.cmsbe`) or keep as is.

## History

- **Project setup / restructuring** (done): monorepo layout (`api/`, `docs/`; other app folders are created when their first slice starts); backend skeleton with Spring Boot, Java 21, Maven wrapper and Actuator health (`/actuator/health`).
