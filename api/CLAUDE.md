# CLAUDE.md (api)

Backend of Lumavo (digital signage CMS). See the root `CLAUDE.md` and `docs/project-overview.md` for the product context.

## Commands

Run from the `api/` folder. Use the Maven wrapper: on Windows/PowerShell it is `.\mvnw.cmd`; in bash it is `./mvnw`.

Requires a Java 25 JDK on `JAVA_HOME`.

```powershell
.\mvnw.cmd spring-boot:run                                    # run the app with profile local (needs the infra/ stack; http://localhost:8080, health at /actuator/health)
.\mvnw.cmd test                                               # unit tests only (Surefire, every *Tests except *IntegrationTests)
.\mvnw.cmd verify                                             # unit + integration tests (Failsafe, *IntegrationTests) + Spotless check; needs Docker running (Testcontainers)
.\mvnw.cmd test -Dtest=SomeServiceTests                       # one unit test class (add #methodName for one method)
.\mvnw.cmd verify "-Dit.test=SignageApplicationIntegrationTests" "-Dtest=NONE" "-Dsurefire.failIfNoSpecifiedTests=false"  # one integration test class (quotes needed in PowerShell for -D args with dots)
.\mvnw.cmd spotless:apply                                     # format all Java code (Palantir Java Format)
.\mvnw.cmd spotless:check                                     # check formatting without changing files
.\mvnw.cmd package                                            # build the jar into target/
```

- Formatting: Spotless with Palantir Java Format. `verify` fails on unformatted code; run `spotless:apply` before committing.
- Test naming decides the runner: `*Tests` run with Surefire in `test`; `*IntegrationTests` (Spring context, Testcontainers) run with Failsafe in `verify`.
- Mockito is loaded as a `-javaagent` in both test plugins (configured in `pom.xml`); if JaCoCo is added, prepend `@{argLine}` to those `argLine`s.

## Architecture

- Maven coordinates `io.github.tek0t0:signage-api`; `spring.application.name=signage-api`.
- Entry point: `SignageApplication` (`@SpringBootApplication`). Component scanning covers `io.github.tek0t0.signage.**`, so new packages must sit under it.
- Modular monolith, packaged by feature: `organization`, `media`, `playlist`, `screen`, `plan`, `player`, `security`, `storage`, `common` under `io.github.tek0t0.signage`. Each module exposes a small public interface and keeps its internals package-private.
- The `MediaStorage` interface and its S3 implementation live only in `storage`; `media` depends on it.
- Flyway migrations go in `src/main/resources/db/migration/`.
- Health, readiness and liveness come from Spring Boot Actuator (`/actuator/health`); do not write custom health controllers.
- Business endpoints live under `/v1/admin/**` and `/v1/player/**` (see `contracts/openapi.yaml`).
- Security (`security` module): stateless JWT resource server; Keycloak proves identity, roles come from our `membership` table (`MembershipAuthoritiesConverter`). Inject `CurrentTenant` for the organization id; never take it from the request. Put `@RequireOperator` (media, playlists, assignment, screens, pairing) or `@RequireOrgAdmin` (organization settings, plan, later users) on write endpoints; `/v1/admin/**` already requires `VIEWER`.
- Tenant repositories (`media`, `playlist`, `screen`) extend `Repository<T, UUID>` and every query method name contains `OrganizationId`; `ArchitectureTests` enforces this.
- Tests with tenant data: `@Import(TenantFixture.class)` (test package `security`), `createTwoOrganizations()`, and `.with(fixture.as(user))` on MockMvc requests. Validate responses with `ApiContract.VALIDATOR`.
