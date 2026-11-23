# F-22 Player app: pairing and polling

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M3 Screens and player |
| **Type** | Feature (player UI) |
| **Priority** | Must |
| **Estimate** | 4 h |
| **Depends on** | F-01, F-21 |
| **Unblocks** | F-23 |
| **Branch** | `feature/f-22-player-app` |

## Goal

*As an installer, I want a pairing screen I can use with a TV remote, so that no keyboard or mouse is needed.*

## Requirements

- **REQ-044** Pairing by short URL and code; device token stored in the browser.
- **REQ-051** Small bundle, conservative browser features.
- **REQ-052** Pairing screen usable with a TV remote, readable from a distance.

## Decisions that apply

- ADR-007: separate app `player-ui/` with Vite; React, or Preact if F-01 shows the bundle budget is missed. Few dependencies; no imports from `admin-ui`.
- Use the TV findings in F-01 (Results).

## Acceptance criteria

- Given no stored token, when `/player` opens, then a large, high-contrast pairing screen appears and works with the remote's arrows and OK button.
- Given a valid code, then the token is stored in the browser and the player starts polling without a reload.
- Given a stored token, then the player polls `GET /v1/player/playlist` every 30 seconds (proposed) with `If-None-Match`, and a 304 changes nothing.
- Given a 401 (token revoked), then the token is cleared and the pairing screen returns.
- Given a network error, then the current content keeps playing and polling backs off.

## Tasks

- [ ] `player-ui/` scaffold with a bundle budget (proposed: under 100 KB gzipped)
- [ ] Generated API types from `contracts/openapi.yaml` (same generation approach as F-09, its own copy; no imports from `admin-ui`)
- [ ] Pairing screen with remote-friendly focus handling
- [ ] Poller with `If-None-Match`, backoff and 401 handling
- [ ] Vitest, ESLint + Prettier (coding standards, Frontend)
- [ ] `player-ui` CI job: lint, type check, tests, build, bundle size check

## Tests

Poller unit tests (304, 401, backoff); manual check with a keyboard as the remote, then on the home TV.

## Learning focus

A small browser app on weak devices, keyboard and remote focus handling.
