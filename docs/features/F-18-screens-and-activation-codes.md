# F-18 Screens and activation codes

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M3 Screens and player |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 8 h |
| **Depends on** | F-11, F-14 |
| **Unblocks** | F-19, F-20 |
| **Branch** | `feature/f-18-screens` |

## Goal

*As an operator, I want to register each TV once and get a short code for it, so that the installer can pair it in seconds.*

## Requirements

- **REQ-038** Unique name, mandatory orientation, immutable ID.
- **REQ-039** 6-character globally unique activation code without look-alike characters.
- **REQ-042** Pairing status shown; regenerating the code revokes the device token.
- **REQ-043** Screen count limited by plan; deleting a screen frees the slot and revokes its token.

## Business rules

- **BR-3** Screen count within the entitlement (unpaired screens count). **BR-4** (screen part) Deleting a screen frees its slot and revokes its token; (playlist part, UI) the playlist delete dialog names the affected screens. **BR-8** Unique names, case-insensitive.

## Decisions that apply

- Code generation and collision retry, role permissions: overview, Features D and F.
- The code is a credential: never logged, shown only to `OPERATOR` and `ORG_ADMIN` (the person pairing the TV needs it). Screen and code endpoints use `@RequireOperator` (role decision in F-08).
- Screen quota check from F-11, inside the create transaction.
- `GET /v1/admin/screens?playlistId=` serves the playlist delete dialog, so `playlist` never depends on `screen`.
- Screen `rotation` (0, 90, 180, 270; default 0): overview, Features D. Already in V1.

## Acceptance criteria

- Given a new screen, then it gets an immutable ID and a 6-character code without 0, O, 1 or I, unique across all organizations. Only operators and admins see the code; a `VIEWER` does not.
- Given a FREE organization with 3 screens (paired or not) and no override, when a 4th is created, then it fails with `QUOTA_EXCEEDED`.
- Given a paired screen, when the code is regenerated, then the state becomes REVOKED until a device pairs again (the token check itself comes in F-20).
- Given a screen is deleted, then its quota slot is freed and its token is revoked.
- Given the screen list, then each row shows orientation, playlist, pairing state and an orientation-mismatch warning if any.
- Given a playlist assigned to 4 screens, when I delete it, then the dialog names the 4 screens.
- Given the create or edit form, then I can set the rotation (0, 90, 180, 270) with a small preview arrow; choosing PORTRAIT suggests 90°. Any other value returns 400.

## Tasks

- [ ] Contract and CRUD endpoints; `POST .../activation-code`; `playlistId` filter on the list
- [ ] Code generator with a secure random source, retried on collision
- [ ] UI: list, create and edit dialog (with rotation and preview arrow), large copyable code view, regenerate with confirmation
- [ ] Playlist delete dialog lists the affected screens

## Tests

BR-3, BR-4 (screen part), BR-8, code alphabet, code hidden from `VIEWER`, `VIEWER` cannot create or change screens (403), cross-tenant 404.

## Learning focus

Secure random generation, handling unique-constraint violations, role-based field visibility.
