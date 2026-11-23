# F-21 Player playlist endpoint

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M3 Screens and player |
| **Type** | Feature (backend, plus a small admin UI change) |
| **Priority** | Must |
| **Estimate** | 4 h |
| **Depends on** | F-17, F-19, F-20 |
| **Unblocks** | F-22, F-28 |
| **Branch** | `feature/f-21-player-endpoint` |

## Goal

*As the player on a TV, I want a small, cache-friendly description of what to play, so that polling costs almost nothing when nothing changed.*

*As a business owner, I want to see which screens are online, so that I don't have to walk to a TV to check it.*

## Requirements

- **REQ-045** Playlist polling with ETag; 304 when unchanged; server time in the response.

## Business rules

- **BR-10** Edits take effect immediately: any change gives a new ETag.

## Decisions that apply

- ADR-008 (refined): the ETag is a hash of the playlist content only, not the server time, or every response would be new. The player reads server time from the HTTP `Date` header, which is present on 200 and 304 alike.
- `showWatermark` comes from the `EntitlementService`, never from a plan code.
- The response carries everything the player needs to evaluate playability itself (overview, Key Flows: Playback Evaluation).
- Screen `orientation` and `rotation`, and `last_seen_at`: overview, Features D. Both columns are already in V1.
- `last_seen_at` is written at most once a minute per screen, so 30-second polling doesn't turn into constant database writes.

## Acceptance criteria

- Given a paired device, when it calls `GET /v1/player/playlist`, then it gets its screen's playlist: items in position order with media URL, type, duration, validity window, status and archived flag, plus `showWatermark` and the screen's `orientation` and `rotation`.
- Given the same content, when the device sends `If-None-Match` with the last ETag, then the response is 304.
- Given a reorder, an assignment change or a rotation change, then the ETag changes.
- Given a screen with no playlist, then the response is an empty playlist (the player shows the fallback).
- Given any response, then the `Date` header is set.
- Given any poll (200 or 304), then the screen's `last_seen_at` is updated, unless it was updated less than a minute ago.
- Given the admin screen list, then each screen shows "Online" (seen in the last 2 minutes), "Last seen 3 h ago" or "Never".

## Tasks

- [ ] Contract for `GET /v1/player/playlist`; `lastSeenAt` in the admin screen response
- [ ] Endpoint behind the device-token filter chain
- [ ] Content hash ETag and `If-None-Match` handling
- [ ] Throttled `last_seen_at` update
- [ ] Online / last-seen badge in the admin screen list

## Tests

200 then 304; ETag changes on reorder, assignment and rotation (archive: F-28, replace: F-30); empty playlist; a device only sees its own screen; `last_seen_at` updated on 200 and 304 but not more than once a minute (fixed `Clock`).

## Learning focus

HTTP caching with ETags and conditional requests; write throttling.
