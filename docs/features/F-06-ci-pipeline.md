# F-06 CI pipeline

| | |
| --- | --- |
| **Status** | Done |
| **Milestone** | M0 Walking skeleton |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 4 h |
| **Depends on** | F-02, F-05 |
| **Unblocks** | F-07, F-10 |
| **Branch** | `feature/f-06-ci-pipeline` |

## Goal

*As the developer, I want every pull request checked automatically, so that main is always deployable.*

## Requirements

- **REQ-053** The OpenAPI contract is verified against the backend in CI. Here: the pipeline that later features plug their checks into.

## Decisions that apply

- Coding standards: `mvn verify` runs unit and integration tests; CI fails on unformatted code (`spotless:check`).
- Each later feature adds its own CI job: OpenAPI lint (F-07), `admin-ui` (F-09), `player-ui` (F-22), image scan (F-31).

## Acceptance criteria

- Given a pull request, when it is pushed, then Maven `verify` (unit and Testcontainers integration tests), `spotless:check` and the dependency scan run, and any failure blocks the merge.
- Given main is green, then the README shows a passing badge.

## Tasks

- [x] PR workflow: Maven `verify` with Testcontainers, `spotless:check`, Maven cache
- [x] Dependency scan
- [x] Branch protection on main
- [x] Badge in README

## Tests

Open a pull request with a failing test and check that the merge is blocked.

## Learning focus

GitHub Actions, Testcontainers in CI, dependency scanning.

## Open points

- ~~Decide before starting: the repository is private.~~ Resolved: the repository is public (see Outcome).
- ~~From F-05: the `ci` Spring profile.~~ Resolved: not needed (see Outcome).

## Outcome

Done 2026-12-02 (PR #1). Every pull request into `main` is built and tested on GitHub, dependency changes are checked for known vulnerabilities, and nothing reaches `main` with a red check.

**What was built**

- `.github/workflows/ci.yml`, on pull requests into `main` and pushes to `main`, read-only by default, in-progress runs cancelled on a new push:
  - Job `API (verify)`: Temurin 25 with the Maven cache, `./mvnw -B verify` (unit tests, Testcontainers integration tests, `spotless:check`). Runs in under a minute.
  - Job `Dependencies (submit + review)`: submits the resolved Maven tree to GitHub's dependency graph (`maven-dependency-submission-action`), and on PRs fails if the PR adds a vulnerable dependency (`dependency-review-action`).
- Repository settings: Dependabot alerts and security updates, secret scanning with push protection.
- Ruleset "main protection": pull request required (0 approvals, merge commits only), both jobs as required checks, no force pushes or deletion, no bypass.
- CI badge in the README; `api/mvnw` marked executable in git.

**Decisions**

- Repository made public (history kept, author email visible; accepted) for free branch protection, unlimited Actions minutes and the portfolio.
- Dependency scan with GitHub's built-in tools (option A) instead of OWASP Dependency-Check or Trivy.
- No `ci` Spring profile: GitHub's Ubuntu runners have Docker, so Testcontainers needs no extra setup.
- Merges to `main` now happen on GitHub (`gh pr merge --merge`); workflow step 10 in `docs/ai-interaction.md` updated.

**Test**

PR #2 with a deliberately failing unit test: `API (verify)` failed, the PR was `BLOCKED`, and `gh pr merge` was refused by the base branch policy. Closed without merging.

**Lessons**

- A Windows-created `mvnw` has mode 100644 in git; Linux runners need `git update-index --chmod=+x api/mvnw`.
- `maven-dependency-submission-action` needs an absolute `directory`.
- The first dependency review on a repository has no `main` snapshot to compare against; it retries and then treats the whole tree as new.
- Maven Central can rate-limit runners (HTTP 429); re-run the failed job. If it repeats, give the `dependencies` job its own cache.

**For later features**

- F-07 adds the OpenAPI lint job, F-09 the `admin-ui` job, F-22 the `player-ui` job, F-31 the image scan; each new job that must pass becomes a required check in the ruleset.
- F-31: consider pinning actions to commit SHAs.
