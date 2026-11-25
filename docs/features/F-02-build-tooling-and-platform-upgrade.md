# F-02 Build tooling and platform upgrade

| | |
| --- | --- |
| **Status** | Done |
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

- [x] Decide: rename the backend artifact and package (`CMS-BE`, `org.sto.cmsbe`) or keep them. Cheap now, expensive later. → Renamed: `io.github.tek0t0:signage-api`, package `io.github.tek0t0.signage`, main class `SignageApplication`.
- [x] Apply the rename: groupId, artifactId, name and description in `pom.xml`; `spring.application.name`; package and main class
- [x] `java.version` 25 and Spring Boot parent 4.2.0 in `api/pom.xml` (currently 21 and 4.1.2)
- [x] `spring.threads.virtual.enabled=true`
- [x] Spotless with Palantir Java Format
- [x] Failsafe for `*IntegrationTests`; rename `CmsBeApplicationTests` (it loads the Spring context) to `SignageApplicationIntegrationTests`
- [x] Update `api/CLAUDE.md` commands (`spotless:apply`, `verify`) and `README.md` (Java 25)

## Tests

The existing context test runs green under Failsafe with `mvnw verify`.

## Learning focus

The Maven lifecycle (`test` vs `verify`), Maven plugins, Spring Boot upgrades.

## Open points

- ~~A Java 25 JDK must be installed locally; the Maven wrapper picks it up from `JAVA_HOME`.~~ Resolved: Java 25.0.4 LTS is installed.

## Outcome

The backend runs on Java 25 and Spring Boot 4.2.0 with virtual threads, has a formatter that fails the build, and separates unit from integration tests. Steps 1–3 were implemented by the developer; steps 4–6 by the assistant on request.

Decisions and inputs for later features:

- **Naming:** Maven coordinates `io.github.tek0t0:signage-api`, root package `io.github.tek0t0.signage`, main class `SignageApplication`, `spring.application.name=signage-api`. "signage" is a neutral domain codename, not a product name; the frontends follow as `signage-admin-ui` and `signage-player-ui`.
- **Virtual threads** verified at runtime: requests run on `tomcat-handler-N` threads (platform threads would be `http-nio-…-exec-N`).
- **Tests:** Surefire excludes `**/*IntegrationTests.java`; Failsafe includes only them (the Boot parent binds its goals). `mvnw test` runs unit tests, `mvnw verify` adds integration tests.
- **Mockito** is loaded as a `-javaagent` in both test plugins (`maven-dependency-plugin:properties`), which removes the Java 25 dynamic-agent warning. If JaCoCo is added, prepend `@{argLine}` to both `argLine`s.
- **Spotless** 3.12.0 with Palantir Java Format 2.103.0 (pom properties); `check` runs in `verify`, last. Palantir also sorts imports and removes unused ones. Spotless prints a harmless `sun.misc.Unsafe` warning on Java 25 (upstream).
- **Line endings:** root `.gitattributes` normalizes all text to LF (`*.cmd`, `*.bat` CRLF), so formatting doesn't depend on a machine's `core.autocrlf`.
- **IntelliJ:** a red parent version after a pom change means the Maven project isn't reloaded yet (Ctrl+Shift+O); trust `mvnw` when the IDE disagrees. In PowerShell, quote `-D` arguments that contain dots.
