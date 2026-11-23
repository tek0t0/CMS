# F-17 Validity windows

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M2 Playlists and validity |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 6 h |
| **Depends on** | F-15, F-16 |
| **Unblocks** | F-21 |
| **Branch** | `feature/f-17-validity-windows` |

## Goal

*As an event manager, I want each poster to have a start and end, so that past events disappear without anyone remembering to remove them.*

## Requirements

- **REQ-035** Optional `validFrom` (inclusive) and `validUntil` (exclusive), stored as UTC.
- **REQ-036** Date-only input defaults to start and end of day in the organization time zone.
- **REQ-037** Expired is computed, never stored; expired items greyed out and suggested for cleanup.

## Business rules

- **BR-2** `validFrom` before `validUntil`. **BR-6** No playable items behaves like an empty playlist. **BR-7** Expired items stay, greyed out, never removed automatically.

## Decisions that apply

- Date-only defaults (end stored as next day 00:00, exclusive): overview, Features C.
- "Now" comes from the injected `Clock`. Timestamps are `Instant` / `timestamptz`; time zones only at the edges.

## Acceptance criteria

- Given `validFrom` equal to or after `validUntil`, then the save fails with a field-level error.
- Given the organization time zone Europe/Sofia and a date-only end of 20 Dec, then `validUntil` is stored as 2026-12-20T22:00Z (21 Dec 00:00 local, exclusive) and shown as "until end of 20 Dec".
- Given an item whose window has ended, then the playlist GET marks it `expired`, and the editor shows it greyed out as "Expired" with a cleanup suggestion. It is never removed automatically.
- Given a window that crosses a daylight-saving change, then the stored instants match the local times entered.
- Given the organization time zone is still UTC and my browser is in Europe/Sofia, then I see a one-time suggestion to switch the organization to Europe/Sofia.
- M2 exit check: build an ordered playlist with validity windows; a stale save returns 409 with a clear message.

## Tasks

- [ ] Contract: `validFrom`, `validUntil` on items; computed `expired` flag on the playlist GET
- [ ] Cross-field validation (BR-2)
- [ ] Computed `expired` flag from the `Clock` bean
- [ ] Date and time inputs in the editor that show the organization time zone; time always visible and editable
- [ ] Organization time zone setting in Settings
- [ ] While the organization time zone is still the default (UTC) and the browser's differs, Settings and the validity editor show a one-time suggestion to switch

## Tests

BR-2 (API validation and the database constraint), date-only defaults, the daylight-saving case, `expired` computed with a fixed `Clock`.

## Learning focus

`java.time` and time zones, cross-field Bean Validation, testing with a fixed clock.
