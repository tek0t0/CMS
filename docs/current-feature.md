# Current Feature

Update this file when you start or finish a slice. `Mode:` is `learning` (developer implements, assistant reviews) or `implement` (assistant writes the code); see `docs/ai-interaction.md`.

## Now

_No slice in progress._

Mode: learning

## Next (suggested order)

1. `infra/docker-compose.yml` with PostgreSQL; add Flyway + Spring Data JPA to `api/` and the first migration (`V1__init.sql`).
2. `contracts/openapi.yaml` skeleton with Problem Details error model.
3. Keycloak + resource server security, `GET /v1/admin/me` with organization provisioning.

Build tooling decided in `coding-standards.md`, not set up yet (fits slice 1 or a small `chore/` slice before it):

- Spotless + Palantir Java Format in `api/pom.xml`.
- Failsafe for `*IntegrationTests`; rename `CmsBeApplicationTests` (it loads the Spring context) to `CmsBeApplicationIntegrationTests`.
- Update `api/CLAUDE.md` commands (`spotless:apply`, `verify`).

Tech stack upgrades decided in `docs/Roadmap/Tech stack review.md`, not applied to `api/` yet (part of F-01 in the roadmap):

- Java 21 → 25 (`java.version` in `api/pom.xml`); Spring Boot 4.1.2 → 4.2.0 (GA on Maven Central).
- `spring.threads.virtual.enabled=true`.
- Spring Modulith (2.2.x for Boot 4.2) with an `ApplicationModules.verify()` test (F-03).
- `README.md` still says Java 21; update it together with the `pom.xml` change.

## Notes

- Open decision: rename backend artifact/package (`CMS-BE`, `org.sto.cmsbe`) or keep as is.

## History

- **Project setup / restructuring** (done): monorepo layout (`api/`, `docs/`; other app folders are created when their first slice starts); backend skeleton with Spring Boot, Java 21, Maven wrapper and Actuator health (`/actuator/health`).
