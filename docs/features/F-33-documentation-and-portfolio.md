# F-33 Documentation and portfolio

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M5 Production-ready MVP |
| **Type** | Docs |
| **Priority** | Must |
| **Estimate** | 6 h |
| **Depends on** | F-01 to F-32 |
| **Unblocks** | F-34 |
| **Branch** | `chore/f-33-docs-portfolio` |

## Goal

*As a portfolio reviewer, I want to understand the system in 10 minutes, so that I can judge the engineering quickly.*

## Decisions that apply

- The ADRs written in F-04 live in `docs/adr/`. This feature brings them up to date with what changed during the build.

## Acceptance criteria

- Given the README, then it has architecture diagrams, run instructions, the live demo link, the CI badge and a short feature tour.
- Given `docs/adr/`, then every ADR matches the system as built (context, decision, consequences).
- Given the demo environment, then Swagger UI shows the published OpenAPI file.

## Tasks

- [ ] README with diagrams and a feature tour
- [ ] ADRs reviewed and updated
- [ ] Swagger UI on the demo
- [ ] Demo seed data and a 3-minute demo script
- [ ] Shared demo account (self-registration is off until the Public launch): login shown in the README, plus a script that resets its data to the seed
- [ ] `CLAUDE.md` files checked against the Definition of Done and architecture rules

## Learning focus

Presenting a project to reviewers; keeping ADRs honest.
