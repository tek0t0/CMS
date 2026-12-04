# F-28 Media rename, archive and restore

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M4 Offline, media management, security |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 5 h |
| **Depends on** | F-13, F-15, F-21 |
| **Unblocks** | F-29, F-30 |
| **Branch** | `feature/f-28-media-rename-archive` |

## Goal

*As an operator, I want to rename and archive media safely, so that the library stays tidy without breaking screens.*

## Requirements

- **REQ-015** Archived media still counts toward storage.
- **REQ-021** Editable display name, unique per organization (case-insensitive); original filename kept.
- **REQ-022** Archive and restore; archived media greyed out in playlists, skipped by the player.

## Business rules

- **BR-7** Archived items stay in playlists, greyed out; the player skips them. **BR-8** Unique names, case-insensitive. **BR-13** Archived media counts toward storage.

## Decisions that apply

- Archive is a status (`ARCHIVED`), not a deletion; restore makes it READY again.
- The player ETag (F-21) is a content hash, so archiving changes it.

## Acceptance criteria

- Given media named "Menu", when another item is renamed "menu", then the response is 409 `NAME_ALREADY_EXISTS`. The original filename never changes.
- Given archived media, then it stays in its playlists greyed out, the player's ETag changes and the player skips it, and it still counts toward storage.
- Given restore, then the media is READY again.

## Tasks

- [ ] `PATCH /v1/admin/media/{id}` for rename, archive, restore
- [ ] UI: inline rename, archive and restore actions, filter by status; archived items greyed out in the playlist editor

## Tests

BR-7, BR-8, BR-13; ETag changes on archive; cross-tenant 404.

## Learning focus

State transitions, partial updates with PATCH.
