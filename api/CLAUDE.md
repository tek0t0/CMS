# CLAUDE.md (api)

Backend of the Digital Signage CMS. See the root `CLAUDE.md` and `docs/project-overview.md` for the product context.

## Commands

Run from the `api/` folder. Use the Maven wrapper: on Windows/PowerShell it is `.\mvnw.cmd`; in bash it is `./mvnw`.

```powershell
.\mvnw.cmd spring-boot:run                                 # run the app (http://localhost:8080, health at /actuator/health)
.\mvnw.cmd test                                            # run all tests
.\mvnw.cmd test -Dtest=CmsBeApplicationTests               # run one test class
.\mvnw.cmd test -Dtest=CmsBeApplicationTests#contextLoads  # run one test method
.\mvnw.cmd package                                         # build the jar into target/
```

No linter or formatter is configured.

## Architecture

- Entry point: `CmsBeApplication` (`@SpringBootApplication`). Component scanning covers `org.sto.cmsbe.**`, so new packages must sit under it.
- Modular monolith, packaged by feature: `organization`, `media`, `playlist`, `screen`, `plan`, `player`, `security`, `storage`, `common` under `org.sto.cmsbe`. Each module exposes a small public interface and keeps its internals package-private.
- The `MediaStorage` interface and its S3 implementation live only in `storage`; `media` depends on it.
- Flyway migrations go in `src/main/resources/db/migration/`.
- Health, readiness and liveness come from Spring Boot Actuator (`/actuator/health`); do not write custom health controllers.
- Business endpoints live under `/v1/admin/**` and `/v1/player/**` (see `contracts/openapi.yaml` once it exists).
