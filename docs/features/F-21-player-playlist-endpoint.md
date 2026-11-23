# F-21 Player playlist endpoint

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M3 Screens and player |
| **Type** | Feature (backend) |
| **Priority** | Must |
| **Estimate** | 3 h |
| **Depends on** | F-17, F-19, F-20 |
| **Unblocks** | F-22, F-28 |
| **Branch** | `feature/f-21-player-endpoint` |

## Goal

*As the player on a TV, I want a small, cache-friendly description of what to play, so that polling costs almost nothing when nothing changed.*

## Requirements

- **REQ-045** Playlist polling with ETag; 304 when unchanged; server time in the response.

## Business rules

- **BR-10** Edits take effect immediately: any change gives a new ETag.

## Decisions that apply

- ADR-008 (refined): the ETag is a hash of the playlist content only, not the server time, or every response would be new. The player reads server time from the HTTP `Date` header, which is present on 200 and 304 alike.
- `showWatermark` comes from the `EntitlementService`, never from a plan code.
- The response carries everything the player needs to evaluate playability itself (overview, Key Flows: Playback Evaluation).

## Acceptance criteria

- Given a paired device, when it calls `GET /v1/player/playlist`, then it gets its screen's playlist: items in position order with media URL, type, duration, validity window, status and archived flag, plus `showWatermark`.
- Given the same content, when the device sends `If-None-Match` with the last ETag, then the response is 304.
- Given a reorder or an assignment change, then the ETag changes.
- Given a screen with no playlist, then the response is an empty playlist (the player shows the fallback).
- Given any response, then the `Date` header is set.

## Tasks

- [ ] Contract for `GET /v1/player/playlist`
- [ ] Endpoint behind the device-token filter chain
- [ ] Content hash ETag and `If-None-Match` handling

## Tests

200 then 304; ETag changes on reorder and assignment (archive: F-28, replace: F-30); empty playlist; a device only sees its own screen.

## Learning focus

HTTP caching with ETags and conditional requests.
