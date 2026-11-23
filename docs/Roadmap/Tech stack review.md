# Tech stack review

Nov 20, 2026 · @Stoyan Mitev

## Verdict

The stack is sound: keep it, with two version upgrades and four small additions. It fits all three goals: practising the technologies Java employers hire for, running as a real production service, and fitting on one small server for a solo developer.

**Change**

1. **Java 21 → Java 25.** Java 25 is the current long-term support release (September 2025). Spring Boot 4 supports it fully.
2. **Spring Boot 4.2**, or 4.1 if 4.2 is not yet GA when you start. Spring Boot 3.5 lost free support on 30 June 2026, so a new project should not start on 3.x.

**Add**

1. **Spring Modulith**, to check and document module boundaries in the modular monolith.
2. **JdbcClient** next to JPA, for the few set-based statements: quota counters, item reorder, cleanup.
3. **Caddy** as the reverse proxy, with automatic HTTPS. The spec does not name one yet.
4. **Virtual threads switched on.** One property, and the blocking servlet model scales further.

**Keep, with care.** Keycloak is the heaviest and most operationally demanding part, at about 1.25 GB of base memory in Keycloak's own sizing guide. It stays because it gives signup, email verification and brute-force protection for free, and because it is common in Java job listings. Give it a container memory limit, and keep a managed provider as the fallback.

**Leave out**, as the spec already does: microservices, Kubernetes, Kafka, RabbitMQ, Redis and WebFlux. None solves a problem this product has. They would mostly add operations work.

## Evaluation criteria

Each component is judged on six criteria, in this order of weight. Learning value comes first because it is the main goal; operating cost matters because everything runs on one small server.

1. **Learning value:** does it practise skills that Java and Spring jobs ask for?
2. **Production fit:** is it a mainstream, supported choice that a reviewer would trust in production?
3. **Footprint:** memory, cost and operations work on one VPS run by one person.
4. **Simplicity:** the fewest moving parts that still meet the spec.
5. **Portability:** can it be swapped later without a rewrite (interfaces, open standards)?
6. **Fit to the spec:** multi-tenancy, offline player, direct uploads, contract-first API.

## Component by component

Every component in the spec has a reason. Most are kept as they are; the rest are version upgrades or small additions, and nothing is replaced. The table gives each one's job in this product and why it was chosen over the obvious alternative. Alternatives in detail follow in the next section.

| Layer | Choice | Its job here | Why this one | Verdict |
| --- | --- | --- | --- | --- |
| Language | Java 21 | Backend language | Long-term support release; records, pattern matching and virtual threads | Upgrade to Java 25, the newer long-term support release |
| Framework | Spring Boot | Application framework | Given. The most-hired Java framework, with first-party pieces for every need below | Use 4.2 (or 4.1) |
| Web layer | Spring Web MVC | REST controllers for both API surfaces | Simple blocking model, easy to debug and test; virtual threads remove the old scaling limit. WebFlux would add complexity for no gain | Keep, switch on virtual threads |
| API security | Spring Security OAuth2 resource server | Validates Keycloak JWTs; method-level role checks | Standard, stateless, no sessions to store; a second filter chain handles device tokens | Keep |
| Identity | Keycloak | Signup, login, email verification, PKCE, brute-force protection | Free and open source; covers every account feature without writing any of it; widely used in Java shops | Keep, with a memory limit and the managed fallback |
| Persistence | Spring Data JPA (Hibernate) | Entities, repositories, optimistic locking | Most common Java persistence stack; `@Version` gives optimistic locking for free | Keep, plus JdbcClient for set-based updates |
| Database | PostgreSQL | All metadata, quotas, tenancy | Strong constraints (partial and expression indexes for case-insensitive names), transactional DDL, `SKIP LOCKED`, optional row-level security later | Keep |
| Migrations | Flyway | Versioned schema changes | Plain SQL files, easy to review; Spring Boot runs it at startup | Keep |
| Object storage | S3 API (AWS SDK v2) behind `MediaStorage` | Presigned uploads, HEAD checks, deletes | The S3 API is the de facto standard, so one implementation works with R2, MinIO and AWS | Keep |
| Production storage | Cloudflare R2 | Stores and serves media to the TVs | No egress fees, which matters because players download every file; a free tier covers the MVP | Keep |
| Local and CI storage | MinIO | S3 stand-in for development and tests | Runs in Docker and Testcontainers; same API as production | Keep |
| API contract | Hand-written OpenAPI | Source of truth for both UIs | Contract-first design; generated TypeScript types stop client and server drifting apart | Keep |
| Error format | RFC 9457 Problem Details | One error shape everywhere | An IETF standard; Spring supports `ProblemDetail` natively | Keep |
| Build | Maven | Build and dependency management | Most common in Java job listings; declarative and predictable | Keep |
| Module boundaries | Package-private modules (+ ArchUnit) | Keeps the monolith from tangling | Cheap discipline that keeps a later split possible | Add Spring Modulith |
| Testing | JUnit, Mockito, spring-security-test, Testcontainers | Unit, security and integration tests | Testcontainers runs real PostgreSQL, MinIO and Keycloak, so tests match production | Keep |
| Admin UI | React + TypeScript | Operator web app | Largest frontend ecosystem and job market; types come from the contract | Keep; build with Vite |
| Player | React + TypeScript | Plays content on TVs, offline | Same tooling as the admin UI | Keep for now; consider Preact if the bundle budget is missed |
| Scheduling | Spring `@Scheduled` | Upload cleanup job | Built in; one instance needs nothing more | Keep; add ShedLock only when running several instances |
| Rate limiting | In-memory limiter (for example Bucket4j) | Pairing and upload limits | One instance, so no shared store is needed | Keep |
| Observability | Actuator, Micrometer, JSON logs, error tracking | Health, metrics, alerts | Built into Spring Boot; Micrometer exports to any backend later | Keep |
| Containers | Docker Compose on one VPS | Runs API, database, Keycloak, proxy | Lowest cost and full control; teaches real operations | Keep |
| Reverse proxy | Not named in the spec | TLS, routing to API, UIs and Keycloak | — | Add Caddy (automatic HTTPS) |
| CI/CD | GitHub Actions | Build, test, scan, deploy | Free for public repositories; next to the code | Keep |
| Messaging and caching | None (REST only) | — | No asynchronous workload or hot data justifies RabbitMQ, Kafka or Redis yet | Keep it that way |

## Alternatives

Each table puts the current choice first and marks it *(current)*. "Fit here" says how the option scores against the criteria above for this product, not in general.

### Backend

**Architecture style**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| Modular monolith *(current)* | One deployable, one database, simple transactions and debugging | Boundaries erode unless enforced | Best: one developer, one server |
| Modular monolith with Spring Modulith | Verifies module boundaries in a test; generates module docs; module events for later decoupling | One more library to learn | Best, recommended addition |
| Microservices | Independent deploys and scaling; popular in job listings | Distributed transactions, service discovery, much more operations work | Poor: no team or scale to justify it |

**Web layer**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| Spring MVC + virtual threads *(current, threads to switch on)* | Simple blocking code; high concurrency without reactive code | Watch for pinning in old libraries | Best |
| Spring WebFlux | Non-blocking end to end; good for streaming | Reactive code is harder to write, test and debug; JPA is blocking | Poor: no streaming need |

**Persistence**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| Spring Data JPA (Hibernate) *(current)* | Most common in jobs; `@Version` locking; less boilerplate | Hidden SQL, N+1 queries, lazy-loading surprises | Good for CRUD |
| JdbcClient (Spring JDBC) | Plain SQL, full control, no ORM surprises | Manual mapping | Good for counters and bulk updates: use alongside JPA |
| jOOQ | Type-safe SQL generated from the schema; great for complex queries | Code generation step; commercial licence for some databases (not PostgreSQL) | Good, but a second paradigm to learn |
| Spring Data JDBC | Simpler than JPA, aggregate-oriented, no lazy loading | Smaller community; fewer features | Fair |
| MyBatis | SQL in mappers, explicit | Less common in Spring Boot jobs today | Fair |

**Database**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| PostgreSQL *(current)* | Expression indexes for case-insensitive uniqueness, `SKIP LOCKED`, row-level security, JSONB | Needs a little tuning and backups like any database | Best |
| MySQL / MariaDB | Very common, simple to run | No expression unique indexes without workarounds; weaker type and constraint features | Fair |
| MongoDB | Flexible documents | Relational data (organizations, playlists, items, screens) and transactional quotas fit SQL better | Poor |

**Migrations**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| Flyway *(current)* | Plain versioned SQL; simple mental model | Some advanced features are paid | Best |
| Liquibase | Database-neutral changelogs, rollback support | XML/YAML changelogs are more verbose | Fair |

**Build**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| Maven *(current)* | Declarative, predictable, most common in Java jobs | Verbose XML; slower builds | Best |
| Gradle | Faster incremental builds; flexible Kotlin DSL | Build logic can grow complex | Good |

### Identity, storage and operations

**Identity provider**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| Keycloak, self-hosted *(current)* | Signup, email verification, password reset, brute-force protection and PKCE out of the box; Organizations feature fully supported since Keycloak 26; common in Java shops | About 1.25 GB base memory; upgrades and realm config are your job | Best for learning and cost, if memory is limited and the realm is kept in Git |
| Spring Authorization Server | Pure Spring; deep OAuth2 learning; light | You build signup, verification, reset and the login UI yourself; weeks of work | Poor for the MVP; a good separate learning project |
| Managed OIDC (Auth0, Clerk, Amazon Cognito, Microsoft Entra External ID) | No servers; polished UIs; quick start | Free tiers and prices change (check before choosing); vendor lock-in; less to learn | Good fallback if Keycloak's memory or operations hurt |
| Zitadel or Authentik | Lighter than Keycloak; modern multi-tenancy | Less common in Java job listings; smaller Spring examples | Fair |

**Object storage**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| Cloudflare R2 *(current)* | No egress fees; free tier of 10 GB, 1 million writes and 10 million reads a month; S3 API | Some S3 features differ (test presigned PUT early, as planned); the free tier is shared by all customers | Best: TVs download every file, so free egress matters |
| AWS S3 | The reference S3; most job-relevant | Egress is charged per GB, which grows with every screen | Good for learning AWS, costly for media delivery |
| Backblaze B2 | Low storage price; S3 API | Smaller ecosystem; egress terms need checking | Fair |
| MinIO or disk on the VPS | No external service; full control | Disk space, backups and bandwidth all land on one server | Poor for production; keep MinIO for local and CI |

**Observability**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| Actuator + Micrometer + JSON logs + hosted error tracking *(current)* | Built into Spring Boot; little memory; enough for one service | No dashboards out of the box | Best for the MVP |
| Add Prometheus + Grafana on the VPS | Real dashboards and alerts; very job-relevant | More memory and maintenance on a small server | Good post-MVP learning step |
| OpenTelemetry to a hosted backend | Traces, metrics and logs in one standard; Spring Boot 4 has an OpenTelemetry starter | Hosted free tiers have limits (check) | Good alternative to self-hosting Grafana |

**Rate limiting**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| In-memory limiter, for example Bucket4j *(current)* | No extra infrastructure; tested in unit tests | Limits reset on restart; per instance only | Best for one instance |
| Limits at the reverse proxy | Stops abuse before it reaches Java | Needs a proxy plugin; harder to make per-user | Fair |
| Redis-backed limiter | Shared across instances | Adds Redis to run | Only when there is more than one instance |

### Frontend, hosting and delivery

**Admin UI**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| React + TypeScript + Vite *(current)* | Largest ecosystem and job market; types generated from OpenAPI | Many choices to make (router, data fetching, forms) | Best |
| Angular | Batteries included; common in Java enterprise teams | Heavier framework and learning curve | Good if targeting enterprise Java roles |
| Vue | Gentle learning curve | Smaller job market than React | Fair |
| Thymeleaf + htmx (server-rendered) | All in Java; no separate frontend build | Loses the contract-first TypeScript client; weaker for drag-and-drop uploads and reordering | Fair; less full-stack practice |

**Player**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| React + TypeScript *(current)* | Same tooling and skills as the admin UI | Larger bundle on weak TV browsers | Good; decide after the TV spike |
| Preact + TypeScript | Almost the same API as React, much smaller bundle | Some React libraries need a compatibility layer | Good if the bundle budget is missed |
| Vanilla TypeScript | Smallest and most predictable on old browsers | More code for state and rendering | Good for very weak TVs |

**Hosting**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| One VPS with Docker Compose *(current)* | Cheapest; full control; teaches Linux, TLS, backups | You run security updates, backups and restores | Best for learning and cost |
| Platform as a service (for example Render, Fly.io, Railway) | No server work; quick deploys | Costs rise per service; Keycloak's memory is expensive there | Good if operations become a burden |
| Kubernetes (for example k3s) | Very job-relevant | Heavy for one server and one developer | Poor for the MVP; a later learning project |
| Managed cloud (for example AWS ECS + RDS) | Job-relevant; managed database and backups | Higher monthly cost; more services to wire up | Fair |

**Reverse proxy**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| Caddy *(recommended)* | Automatic HTTPS certificates; short config | Less common than Nginx in job listings | Best |
| Nginx | Industry standard; huge documentation | Certificates via certbot; more config | Good |
| Traefik | Configures itself from Docker labels | More concepts to learn | Good |

**CI/CD**

| Option | Pros | Cons | Fit here |
| --- | --- | --- | --- |
| GitHub Actions *(current)* | Next to the code; free minutes for public repositories; huge marketplace | Vendor-specific YAML | Best |
| GitLab CI | Strong built-in pipelines and registry | Moves the repository to GitLab | Fair |
| Jenkins | Common in older enterprises | A server to run and maintain | Poor |

## Recommended changes and ADRs

All eight changes fit into M0 and add about 3 to 4 hours in total. Update the two spec files and record each decision in the ADR named.

| # | Change | Why | Effort | ADR |
| --- | --- | --- | --- | --- |
| 1 | Java 25 instead of Java 21 | Current long-term support release; supported by Spring Boot 4 | Minutes (one property, one base image) | ADR-001 |
| 2 | Spring Boot 4.2 (4.1 if 4.2 is not GA yet) | 3.x free support has ended; 4.x brings Jackson 3, built-in API versioning and an OpenTelemetry starter | Minutes now, a migration later if skipped | ADR-001 |
| 3 | `spring.threads.virtual.enabled=true` | Blocking code with high concurrency; no reactive code needed | Minutes | ADR-001 |
| 4 | Spring Modulith with `ApplicationModules.verify()` in a test | Enforces the module boundaries the spec asks for and documents them; keep ArchUnit for the tenant rule | 1 h | ADR-001 |
| 5 | JdbcClient for quota counters, item reorder and the cleanup job | Atomic, set-based SQL is clearer in plain SQL than in JPA | Part of F-11, F-27, F-15 | ADR-005 |
| 6 | Caddy as the reverse proxy | Automatic HTTPS, one short config file | 1 h, part of F-10 | New ADR-009 |
| 7 | Keycloak container memory limit and server size: 4 GB minimum, 8 GB comfortable | Keycloak's base memory is about 1.25 GB; PostgreSQL, the API and the proxy share the rest | Part of F-10 | ADR-003 |
| 8 | Player framework decided after the TV spike: React, or Preact if the bundle budget is missed | Weak TV browsers are the biggest technical risk | Decision only | ADR-007 |

**Tenant resolution (Q3) after this review.** Keycloak Organizations is fully supported since Keycloak 26 and can put organization membership in the token. The plan still recommends our own `membership` table. Our backend creates the organization on first login, so using Keycloak Organizations would mean extra admin-API calls and keeping two copies in sync. Revisit when invitations arrive, because Keycloak can then own the membership flow.

**What not to add yet:** Redis, RabbitMQ or Kafka, Kubernetes, a CDN, native images (GraalVM). Each has a clear trigger in the backlog or risk register. None is needed for the MVP.

## Sources

- [Spring Boot 4.1 release and 4.2 timing (InfoQ)](https://infoq.com/news/2026/06/spring-boot-4-1)
- [Spring Boot 4.2 schedule and support calendar](https://ecorpit.com/spring-boot-4-1-end-of-support-2027/)
- [Spring Boot versions and end-of-life dates (HeroDevs)](https://www.herodevs.com/blog-posts/spring-boot-versions-eol-dates-and-latest-releases-april-2026)
- [Spring Framework 7 and Spring Boot 4 (InfoQ)](https://www.infoq.com/news/2025/11/spring-7-spring-boot-4)
- [Java 25 LTS overview](https://pcsalt-blog.pages.dev/java/java-25-whats-new/)
- [Keycloak 26.0.0 release: Organizations fully supported](https://www.keycloak.org/2024/10/keycloak-2600-released.html)
- [Keycloak memory and CPU sizing](https://www.keycloak.org/high-availability/concepts-memory-and-cpu-sizing)
- [Cloudflare R2 pricing](https://developers.cloudflare.com/r2/pricing)
