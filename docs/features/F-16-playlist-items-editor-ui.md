# F-16 Playlist items editor UI

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M2 Playlists and validity |
| **Type** | Feature (admin UI) |
| **Priority** | Must |
| **Estimate** | 6 h |
| **Depends on** | F-13, F-15 |
| **Unblocks** | F-17 |
| **Branch** | `feature/f-16-playlist-editor-ui` |

## Goal

*As an operator, I want to add, order and time slides in one screen and save once, so that changes reach the TVs immediately.*

## Requirements

- **REQ-030** Per-item display duration.
- **REQ-033** Orientation mismatch warns, never blocks.
- **REQ-058** Clear status badges; confirm destructive actions.

## Decisions that apply

- The editor saves the whole list with the version it loaded (F-15).
- Only READY media is offered in the picker.

## Acceptance criteria

- Given the editor, then I can add READY media from a picker, reorder by drag and by keyboard, edit durations and remove items, and unsaved changes are clearly marked.
- Given a save that returns 409 `STALE_VERSION`, then the UI says the playlist changed elsewhere and offers to reload, keeping my unsaved list visible.
- Given portrait media in a landscape playlist, then the item shows a warning badge.
- Given "Duplicate" in the playlist list, then the copy appears.

## Tasks

- [ ] Media picker (READY only)
- [ ] Drag and keyboard reorder, duration input, remove, unsaved-changes state
- [ ] 409 handling with reload offer; orientation warning badges
- [ ] Duplicate action in the playlist list

## Tests

Component tests for reorder and the 409 flow; browser check.

## Learning focus

Editing state in React, drag and drop with keyboard accessibility, conflict handling in the UI.
