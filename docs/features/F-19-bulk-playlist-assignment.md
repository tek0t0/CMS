# F-19 Bulk playlist assignment

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M3 Screens and player |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 4 h |
| **Depends on** | F-15, F-18 |
| **Unblocks** | F-21 |
| **Branch** | `feature/f-19-bulk-assignment` |

## Goal

*As a business owner, I want to send one playlist to 10 screens at once, so that a menu or price change takes one click.*

## Requirements

- **REQ-040** At most one playlist per screen; many screens may share one.
- **REQ-041** Multi-select assignment of one playlist to many screens.

## Business rules

- **BR-1** One foreign screen ID makes the whole request 404. **BR-5** Orientation mismatches warn but never block.

## Decisions that apply

- `OPERATOR` and `ORG_ADMIN` may assign (`@RequireOperator`; overview, Features F).
- All or nothing: one transaction for the whole request.

## Acceptance criteria

- Given 10 selected screens and a playlist, when I assign, then all 10 change in one transaction and the response lists any orientation mismatches as warnings.
- Given one screen ID from another organization in the request, then the whole request returns 404 and nothing changes.
- Given "No playlist", then the selected screens are unassigned.

## Tasks

- [ ] `POST /v1/admin/screens/assign-playlist`
- [ ] UI multi-select with an action bar

## Tests

All-or-nothing, warnings in the response, foreign screen ID returns 404 and nothing changes. "Players pick it up on the next poll" is proven in F-21 (ETag changes on assignment).

## Learning focus

Bulk operations in one transaction, warnings vs errors in an API response.
