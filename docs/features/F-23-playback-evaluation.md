# F-23 Playback evaluation

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M3 Screens and player |
| **Type** | Feature (player logic) |
| **Priority** | Must |
| **Estimate** | 4 h |
| **Depends on** | F-22 |
| **Unblocks** | F-24 |
| **Branch** | `feature/f-23-playback-evaluation` |

## Goal

*As a business owner, I want screens to show only current content even when the TV clock is wrong, so that past events and expired promotions never appear.*

## Requirements

- **REQ-046** Clock offset from server time; validity evaluated locally.

## Business rules

- **BR-6** No playable items behaves like an empty playlist. Playable = inside its window, not archived, and READY.
- **BR-7** Archived or expired items are skipped.

## Decisions that apply

- `offset = serverTime - deviceTime`, with server time from the HTTP `Date` header (F-21).
- `validFrom` inclusive, `validUntil` exclusive.
- Evaluation steps: overview, Key Flows (Playback Evaluation).

## Acceptance criteria

- Given the TV clock is 2 hours wrong, then validity windows are still applied correctly.
- Given a playlist, then only items inside their window, READY and not archived are returned, in position order, each with its duration.
- Given nothing is playable (no playlist, empty, or all expired or archived), then the result is "show fallback".

## Tasks

- [ ] Clock offset calculation from the `Date` header
- [ ] Pure evaluation function: (playlist, now + offset) → items to play or fallback
- [ ] Table-driven unit tests

## Tests

Table-driven tests: inside, before and after the window; exact boundaries (`validFrom` inclusive, `validUntil` exclusive); archived; not READY; all filtered out → fallback (BR-6); wrong device clock.

## Learning focus

Pure functions and table-driven tests; keeping business rules out of rendering code.
