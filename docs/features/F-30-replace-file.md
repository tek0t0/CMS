# F-30 Replace file

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M4 Offline, media management, security |
| **Type** | Feature |
| **Priority** | Should |
| **Estimate** | 5 h |
| **Depends on** | F-28, F-29 |
| **Unblocks** | none |
| **Branch** | `feature/f-30-replace-file` |

## Goal

*As an operator, I want to replace a menu image without rebuilding playlists, so that a price change takes one upload.*

## Requirements

- **REQ-024** Replace file keeping the Media ID and playlist references; new storage key.

## Decisions that apply

- Replacing writes a **new storage key**, then deletes the old object afterwards (keys stay immutable, so caches stay correct). A failed old-object deletion goes into the F-27 retry table.
- The player ETag (F-21) is a content hash, so a replace changes it.

## Acceptance criteria

- Given an upload whose name already exists, then the UI offers "Replace" alongside "Rename".
- Given a confirmed replace that passes validation, then the media ID and playlist items are unchanged, a new storage key is used, players get a new ETag, the old object is deleted afterwards, and storage changes by the size difference.
- Given a replacement that fails validation, then the original stays untouched.

## Tasks

- [ ] Replace mode on initiate and finalize (new key, swap on success)
- [ ] UI choice on name clash

## Tests

References kept, ETag changes, storage changes by the size difference, a failed replace leaves the original.

## Learning focus

Reusing an existing flow safely; swap-on-success patterns.
