# F-29 Media delete

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M4 Offline, media management, security |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 5 h |
| **Depends on** | F-27, F-28 |
| **Unblocks** | F-30 |
| **Branch** | `feature/f-29-media-delete` |

## Goal

*As an operator, I want to delete media and see first which playlists it affects, so that I never break a screen by surprise.*

## Requirements

- **REQ-023** Delete with confirmation listing affected playlists; removes their items.

## Business rules

- **BR-4** (media part) Deleting media removes its playlist items, after confirmation.

## Decisions that apply

- The affected playlists come from `GET /v1/admin/playlists?mediaId=` (playlist depends on media, not the other way round).
- Items, playlist versions and storage usage change in one transaction. The object is deleted after commit; a failure is recorded in the retry table from F-27.
- Removing items inside the media delete transaction needs `media` → `playlist`, which with `playlist` → `media` (F-15) is a Spring Modulith cycle. Decide at the start: a synchronous in-transaction event that `playlist` listens to, or the delete orchestrated from `playlist`.

## Acceptance criteria

- Given media used in 2 playlists, when I delete it, then the dialog names both playlists.
- On confirm, its items are removed and both playlist versions go up in one transaction, storage is freed, and the object is deleted after commit.
- Given the object deletion fails, then a retry record is written and F-27's job deletes it later.

## Tasks

- [ ] Usage filter on the playlist list: `GET /v1/admin/playlists?mediaId=`
- [ ] `DELETE /v1/admin/media/{id}`: transactional delete, object deletion after commit, retry record on failure
- [ ] UI: delete dialog listing playlists

## Tests

BR-4 (media part); versions go up; storage freed; failed object deletion leaves a retry record; Spring Modulith verification still passes; cross-tenant 404.

## Learning focus

Side effects outside a transaction (after-commit actions), module events.
