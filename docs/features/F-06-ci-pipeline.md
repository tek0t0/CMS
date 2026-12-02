# F-06 CI pipeline

| | |
| --- | --- |
| **Status** | In progress |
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

- Decide before starting: the repository is private. Private repositories on GitHub Free have a limited number of Actions minutes a month, and branch protection on a private repository needs a paid plan. Making the repository public solves both.
- From F-05: the `ci` Spring profile was deferred to here. Tests get their database from Testcontainers without a profile; create `application-ci.properties` only if CI needs settings of its own.
