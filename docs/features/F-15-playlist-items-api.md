# F-15 Playlist items API

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M2 Playlists and validity |
| **Type** | Feature (backend) |
| **Priority** | Must (duplicate action: Could) |
| **Estimate** | 7 h |
| **Depends on** | F-12, F-14 |
| **Unblocks** | F-16, F-17, F-19, F-21, F-28 |
| **Branch** | `feature/f-15-playlist-items-api` |

## Goal

*As an operator, I want to save the full ordered list of slides in one request, so that changes reach the TVs immediately and parallel edits never overwrite each other silently.*

## Requirements

- **REQ-029** Ordered items; an empty playlist is valid; the same media may repeat.
- **REQ-030** Per-item display duration.
- **REQ-031** Reorder by sending the full ordered list plus version; 409 on a stale version.
- **REQ-032** Edits take effect immediately after saving.
- **REQ-033** Orientation mismatch (media vs playlist) warns, never blocks.
- **REQ-034** Duplicate playlist action (Could).

## Business rules

- **BR-5** Orientation mismatches warn but never block. **BR-10** Edits take effect immediately. **BR-14** Stale version returns 409.

## Decisions that apply

- Dense positions and READY-only media: overview, Features B.
- ADR-005: the item rewrite is set-based SQL through JdbcClient; `@Version` on `Playlist`.
- Media orientation is derived from width and height, never stored.
- `playlist` depends on `media` (READY check); not the other way round.

## Acceptance criteria

- Given playlist version 4, when I save the full ordered list with version 4, then it is stored with positions 0 to n-1 and version 5.
- Given someone saved in the meantime, when I save with version 4, then the response is 409 `STALE_VERSION`.
- Given an empty list, then saving is valid. Given the same media twice, both items are kept.
- Given portrait media in a landscape playlist, then it saves and the response carries a warning (BR-5).
- Given media that is not READY or belongs to another organization, then the save is rejected.
- Given an image item without a duration, then it defaults to 10 seconds (proposed).
- Given "Duplicate", then a copy named "\<name> (copy)" with the same items is created.

## Tasks

- [ ] Contract: `GET` playlist with items (media status, derived orientation), `PUT .../items` with version, `POST .../duplicate`
- [ ] Replace-all save in one transaction with a version check (item rewrite with JdbcClient)
- [ ] Duplicate endpoint

## Tests

Parallel saves (BR-14), orientation warning (BR-5), dense positions, READY-only, foreign media rejected, duplicate copies items.

## Learning focus

Optimistic locking, JPA relationships, mixing JPA and JdbcClient in one transaction.
