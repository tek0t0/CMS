# F-02 Build tooling and platform upgrade

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M0 Walking skeleton |
| **Type** | Chore |
| **Priority** | Must |
| **Estimate** | 2 h |
| **Depends on** | none |
| **Unblocks** | F-03, F-05, F-06 |
| **Branch** | `chore/f-02-platform-upgrade` |

## Goal

*As the developer, I want the backend on the agreed platform and build tooling before any feature code, so that every later commit is built, formatted and tested the same way.*

## Decisions that apply

- ADR-001: Java 25 (LTS), Spring Boot 4.2, Spring MVC with virtual threads (overview, Tech Stack).
- Coding standards: Spotless with Palantir Java Format; unit tests on Surefire (`mvn test`), `*IntegrationTests` on Failsafe (`mvn verify`).

## Acceptance criteria

- Given the API, when it is built, then it compiles with Java 25 and Spring Boot 4.2.0, and the app starts with virtual threads enabled.
- Given an unformatted Java file, when `spotless:check` runs, then the build fails; `spotless:apply` fixes it.
- Given `mvnw test`, then only unit tests run; `mvnw verify` also runs `*IntegrationTests`.

## Tasks

- [ ] Decide: rename the backend artifact and package (`CMS-BE`, `org.sto.cmsbe`) or keep them. Cheap now, expensive later.
- [ ] `java.version` 25 and Spring Boot parent 4.2.0 in `api/pom.xml` (currently 21 and 4.1.2)
- [ ] `spring.threads.virtual.enabled=true`
- [ ] Spotless with Palantir Java Format
- [ ] Failsafe for `*IntegrationTests`; rename `CmsBeApplicationTests` (it loads the Spring context) to `CmsBeApplicationIntegrationTests`
- [ ] Update `api/CLAUDE.md` commands (`spotless:apply`, `verify`) and `README.md` (Java 25)

## Tests

The existing context test runs green under Failsafe with `mvnw verify`.

## Learning focus

The Maven lifecycle (`test` vs `verify`), Maven plugins, Spring Boot upgrades.

## Open points

- A Java 25 JDK must be installed locally; the Maven wrapper picks it up from `JAVA_HOME`.
