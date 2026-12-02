# Digital Signage CMS

[![CI](https://github.com/tek0t0/CMS/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/tek0t0/CMS/actions/workflows/ci.yml)

Working title. A cloud-hosted, multi-tenant platform for managing what plays on many screens from one place: upload media, build playlists with start and end dates, and assign them to screens running a lightweight browser player.

Status: early development. See [docs/project-overview.md](docs/project-overview.md) for the full design and [docs/adr/](docs/adr/README.md) for the architecture decisions.

## Repository layout

| Folder       | Contents                                         |
| ------------ | ------------------------------------------------ |
| `api/`       | Spring Boot 4.2 backend (Java 25, Maven)         |
| `admin-ui/`  | React + TypeScript admin app (planned)           |
| `player-ui/` | Lightweight React + TypeScript player (planned)  |
| `contracts/` | Hand-written OpenAPI contract (planned)          |
| `infra/`     | Docker Compose for local services (PostgreSQL, SeaweedFS, Keycloak, Mailpit) |
| `docs/`      | Project overview, specifications, ADRs           |

## Running the backend

Requires a Java 25 JDK (`JAVA_HOME`); the Maven wrapper downloads Maven itself.

```bash
cd api
./mvnw spring-boot:run      # http://localhost:8080, health at /actuator/health
./mvnw test                 # unit tests
./mvnw verify               # unit + integration tests, formatting check
./mvnw spotless:apply       # format the code
```
