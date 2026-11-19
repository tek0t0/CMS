# Digital Signage CMS

Working title. A cloud-hosted, multi-tenant platform for managing what plays on many screens from one place: upload media, build playlists with start and end dates, and assign them to screens running a lightweight browser player.

Status: early development. See [docs/project-overview.md](docs/project-overview.md) for the full design.

## Repository layout

| Folder       | Contents                                         |
| ------------ | ------------------------------------------------ |
| `api/`       | Spring Boot backend (Java 21, Maven)             |
| `admin-ui/`  | React + TypeScript admin app (planned)           |
| `player-ui/` | Lightweight React + TypeScript player (planned)  |
| `contracts/` | Hand-written OpenAPI contract (planned)          |
| `infra/`     | Docker Compose for local services (planned)      |
| `docs/`      | Project overview, specifications, ADRs           |

## Running the backend

```bash
cd api
./mvnw spring-boot:run      # http://localhost:8080
./mvnw test
```
