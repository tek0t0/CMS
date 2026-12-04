# F-14 Playlist management

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M2 Playlists and validity |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 4 h |
| **Depends on** | F-08, F-09 |
| **Unblocks** | F-15, F-18 |
| **Branch** | `feature/f-14-playlist-management` |

## Goal

*As an operator, I want separate playlists for menus and events, so that each screen shows the right kind of content.*

## Requirements

- **REQ-028** Unique name per organization, mandatory orientation.

## Business rules

- **BR-4** (playlist part) Deleting a playlist unassigns its screens; they show the fallback.
- **BR-8** Names unique per organization, case-insensitive.

## Decisions that apply

- `screen.playlist_id` has `ON DELETE SET NULL` (V1), which implements the unassign.
- No `playlist` → `screen` module dependency: the delete dialog's list of affected screens comes from `GET /v1/admin/screens?playlistId=`, built in F-18.

## Acceptance criteria

- Given a new playlist, then a name and an orientation are required. A name that differs only in case from an existing one returns 409.
- Given a playlist assigned to screens, when I delete it after confirming, then those screens have no playlist.
- Given another organization's playlist, then every endpoint returns 404.

## Tasks

- [ ] Contract and CRUD endpoints (create, list, get, rename and orientation change, delete)
- [ ] UI: list, create dialog, delete with confirmation

## Tests

BR-4 (playlist part; insert screens directly in the test, screen CRUD comes in F-18), BR-8, cross-tenant 404.

## Learning focus

Contract-first CRUD, case-insensitive uniqueness, database-level cascades.
