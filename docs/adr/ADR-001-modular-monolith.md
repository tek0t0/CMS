# ADR-001: Modular monolith on Java 25 and Spring Boot 4.2

| | |
| --- | --- |
| **Status** | Decided |
| **Date** | 2026-11-26 |
| **Related** | F-02 (platform upgrade), `docs/coding-standards.md` |

## Context

One developer builds and runs the product on one small server. The domain has clear areas (organizations, media, playlists, screens, plans, player) that will grow at different speeds, and some may need to move out later. The project is also a portfolio piece, so the stack should be mainstream Java that employers hire for and that a reviewer trusts in production.

Spring Boot 3.5 lost free support in June 2026, so a new project should not start on 3.x. Java 25 is the current long-term support release.

Boundaries inside a monolith erode quietly unless something checks them.

## Decision

- One deployable Spring Boot 4.2 application on Java 25, built with Maven.
- Spring Web MVC (blocking) with virtual threads switched on (`spring.threads.virtual.enabled=true`). No WebFlux.
- Package by feature under `io.github.tek0t0.signage` (`organization`, `media`, `playlist`, `screen`, `plan`, `player`, `security`, `storage`, `common`). Packages stay flat; repositories and entities are package-private; modules talk only through each other's public service and DTOs.
- Spring Modulith's `ApplicationModules.verify()` runs in a test and fails the build on boundary violations or cycles. ArchUnit covers only the rules Modulith cannot express.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Microservices | Distributed transactions, service discovery and much more operations work, with no team or scale to justify them |
| Layered monolith (`controller` / `service` / `repository` packages) | Package-private visibility cannot hide a module's internals, so every query can bypass the service and its tenant filter |
| Modular monolith without Modulith (convention + ArchUnit only) | Works, but needs hand-written rules for what Modulith checks and documents out of the box |
| Spring WebFlux | Reactive code is harder to write, test and debug; JPA is blocking anyway; there is no streaming need |
| Java 21 / Spring Boot 3.5 | Older LTS; 3.x is out of free support |

## Consequences

**Positive**

- One process, one database, plain local transactions and simple debugging.
- Each module hides its persistence, so tenant filtering lives in one place per module.
- Boundaries are checked on every build, and Modulith can generate module documentation for the README.
- Virtual threads give high concurrency with simple blocking code.

**Negative**

- Flat packages get large as modules grow; sub-packages would break package-private access.
- Virtual threads move the bottleneck to the database connection pool, so transactions must stay short. Old libraries that pin carrier threads need watching.
- Spring Boot 4 is new; some third-party libraries and examples still target 3.x.

**Revisit when**

- A module needs to scale or deploy independently, or a second team works on it.
