# Current Feature

The one feature in progress. Its full spec lives in `docs/features/`; the workflow is in `docs/ai-interaction.md`. `Mode:` is `learning` (developer implements, assistant reviews) or `implement` (assistant writes the code).

## Now

**F-06 CI pipeline** · [spec](features/F-06-ci-pipeline.md)

Mode: learning
Branch: `feature/f-06-ci-pipeline`
Started: 2026-12-02

### Goal

*As the developer, I want every pull request checked automatically, so that main is always deployable.*

### Acceptance criteria

- Given a pull request, when it is pushed, then Maven `verify` (unit and Testcontainers integration tests), `spotless:check` and the dependency scan run, and any failure blocks the merge.
- Given main is green, then the README shows a passing badge.

### Tasks

- [x] PR workflow: Maven `verify` with Testcontainers, `spotless:check`, Maven cache
- [x] Dependency scan
- [x] Branch protection on main
- [x] Badge in README

### Decisions and notes

- Secret scan before deciding on visibility (2026-12-02): the full git history (24 commits) holds no real credentials. Matches are placeholders, local-only example values (`.env.example`, `s3.json`) or code that reads variables; no R2 account ID, public bucket URL or presigned signature. Commits carry the author email.
- Decided (2026-12-02): the repository becomes **public**, history kept as it is (the existing commits show the author email; accepted). Reasons: branch protection is only free on public repositories (needed for "any failure blocks the merge"), unlimited Actions minutes on standard runners, and the portfolio goal. Future commits should use the GitHub noreply email.
- PR workflow done (2026-12-02, PR #1): `.github/workflows/ci.yml`, job `api` on `ubuntu-latest`, `actions/checkout@v7`, `actions/setup-java@v6` (Temurin 25, `cache: maven` keyed on `api/pom.xml`), `./mvnw -B verify`; `permissions: contents: read`; concurrency cancels in-progress runs per ref. `api/mvnw` needed the executable bit in git (`git update-index --chmod=+x`; created on Windows as 100644). First run green in under a minute: Testcontainers started `postgres:18.7` in 4.5 s, Flyway applied V1, 3 integration tests, `spotless:check` passed, Maven cache saved. Action versions are major tags; pinning to commit SHAs is a later hardening step (F-31).
- Dependency scan done (2026-12-02), option A (GitHub built-in, free on public repositories):
  - Repository settings on: Dependabot alerts, Dependabot security updates, secret scanning with push protection.
  - Job `dependencies` in `ci.yml` (PRs and pushes to `main`, `contents: write` for this job only): `advanced-security/maven-dependency-submission-action@v6` resolves the full Maven tree and submits it (GitHub only parses `pom.xml` statically: no parent-managed versions, no transitive dependencies); on PRs, `actions/dependency-review-action@v5` fails the run if the PR adds a dependency with a known vulnerability (any severity; `retry-on-snapshot-warnings` waits for the snapshot).
  - Trap: the submission action's `directory` must be absolute (`${{ github.workspace }}/api`); a relative `api` made it look for `api/api/mvnw`.
  - First green run: 139 resolved packages reviewed (Hibernate, Jackson 3, Testcontainers…), no vulnerable packages. Because `main` has no snapshot yet, the review treated the whole tree as additions and spent about 2 minutes retrying "snapshots do not match"; this goes away once the merge to `main` submits the first `main` snapshot.
  - Harmless warnings in the submission log: HTTP 401 for metadata from extra repositories declared in Flyway's POMs (GitHub Packages, Redgate feed); resolution still succeeds from Maven Central.
- Branch protection done (2026-12-02): repository ruleset "main protection" (id 28570625) on the default branch, active, **no bypass actors**: require a pull request (0 approvals, solo developer; merge method "merge" only), required status checks `API (verify)` and `Dependencies (submit + review)` (GitHub Actions app), block force pushes and deletion. Consequence: no direct pushes to `main`; merges happen on GitHub with `gh pr merge --merge` (workflow step 10 in `docs/ai-interaction.md` updated).
  - Test from the spec (PR #2, throwaway branch from the F-06 branch with a deliberately failing unit test): `API (verify)` failed (`expected: 3 but was: 2`), the PR showed `mergeStateStatus: BLOCKED`, and `gh pr merge` was refused with "the base branch policy prohibits the merge". PR closed without merging, branch deleted.
- Decided (2026-12-02): no `ci` Spring profile. GitHub's Ubuntu runners have Docker, so Testcontainers works as it does locally, and the tests need no profile. Revisit only if CI needs settings of its own.

## Next

F-07 API foundation. Features run in ID order (F-01 to F-34); see `docs/features/README.md`.

Carried over from F-01, before the customer pilot: autostart after a power cut on the TV (try Fully Kiosk Browser first), plus autoplay, storage quota, user agent and screensaver checks. See the F-01 Outcome.

## History

- **Project setup / restructuring** (done): monorepo layout (`api/`, `docs/`; other app folders are created when their first slice starts); backend skeleton with Spring Boot, Java 21, Maven wrapper and Actuator health (`/actuator/health`).
- **F-01 Spike: Real TV check** (done, 2026-11-25): GO for the Demo MVP; the Sony Bravia (Android TV 12) runs the player in Signital Player Browser (modern JS, service worker, images, rotation, H.264 video), but nothing autostarts after a power cut, which must be solved before the pilot. [spec](features/F-01-spike-real-tv-check.md)
- **F-02 Build tooling and platform upgrade** (done, 2026-11-25): backend renamed to `io.github.tek0t0:signage-api` and moved to Java 25 and Spring Boot 4.2.0 with virtual threads, Spotless with Palantir Java Format, unit and integration tests split between Surefire and Failsafe, and LF line endings via `.gitattributes`. [spec](features/F-02-build-tooling-and-platform-upgrade.md)
- **F-03 Spike: R2 presigned PUT** (done, 2026-11-25): GO; browser uploads with presigned PUT work on an EU-jurisdiction R2 bucket, including parallel uploads, with 10 quirks recorded for F-12 (jurisdiction in the endpoint, signed headers must be CORS-allowed, verbose R2 errors, MinIO allows all CORS origins). [spec](features/F-03-spike-r2-presigned-put.md)
- **F-04 ADR baseline** (done, 2026-11-26): `docs/adr/` with a template, ADR-001 to ADR-009 and an index, linked from the README; ADR-007 Decided (React), ADR-005 counter mechanism proposed until F-11, ADR-008 Proposed until F-21. [spec](features/F-04-adr-baseline.md)
- **F-05 Local environment and schema baseline** (done, 2026-12-02): Docker Compose stack in `infra/` (PostgreSQL, SeaweedFS with an access-rule health check, Keycloak 8180 with the `signage` realm imported from JSON, Mailpit), JPA and Flyway in `api/` with `V1__init.sql` and the FREE plan seed, `local`/`prod` profiles and Testcontainers integration tests. [spec](features/F-05-local-environment-and-schema.md)
