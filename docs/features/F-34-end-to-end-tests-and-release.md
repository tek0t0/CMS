# F-34 End-to-end tests and release

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M5 Production-ready MVP |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 8 h |
| **Depends on** | F-01 to F-33 |
| **Unblocks** | MVP release |
| **Branch** | `feature/f-34-e2e-release` |

## Goal

*As the developer, I want one test that walks the whole product, so that I can release with confidence.*

## Decisions that apply

- This is the **Demo MVP** gate: a live product with the friend's bar as the first tenant. Public launch items (single-use codes, deletion flow, legal pages, abuse monitoring) come after.
- The bar's 12-screen override is set with the SQL runbook from F-11.

## Acceptance criteria

- Given a clean environment, when the end-to-end suite runs, then it covers signup, upload, a playlist with a validity window, screen creation, player pairing, and the player showing the image.
- Given the release checklist is complete, then v1.0.0 is tagged and every screen at the bar runs on the product.
- M5 exit check: the end-to-end suite is green; metrics, alerts and backups work; a restore has been tested; README and ADRs are published; all screens at the bar run on the product.

## Tasks

- [ ] End-to-end suite in CI (upload, playlist, pairing, player fetch)
- [ ] Release checklist: migrations reviewed, backups verified, secrets rotated from development values
- [ ] Rollout to all bar screens with the override set to 12
- [ ] Tag v1.0.0; release notes

## Learning focus

End-to-end tests in CI, release tagging, rollout.

## Open points

- Choose the end-to-end tool (new dependency; say why).
