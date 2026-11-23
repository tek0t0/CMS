# F-20 Pairing and device token

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M3 Screens and player |
| **Type** | Feature (backend) |
| **Priority** | Must |
| **Estimate** | 6 h |
| **Depends on** | F-18 |
| **Unblocks** | F-21, F-31 |
| **Branch** | `feature/f-20-pairing` |

## Goal

*As an installer at the TV, I want to type a code and be done, so that I never touch the TV again.*

## Requirements

- **REQ-042** Regenerating the code revokes the device token.
- **REQ-044** Pairing by short URL and code; long-lived device token.
- **REQ-055** Rate limit on pairing; codes and tokens never logged.

## Business rules

- **BR-1** A device token reads only its own screen's data.

## Decisions that apply

- Two security contexts (overview, Security and Multi-tenancy): admin JWT and device token (stored hashed). A separate Spring Security filter chain for `/v1/player/**`.
- Last pairing wins: one physical device per screen.
- In-memory rate limiter (for example Bucket4j); one instance, so no shared store.
- Single-use codes with expiry belong to the Public launch gate, not this feature.

## Acceptance criteria

- Given a valid code, when the player calls `POST /v1/player/pair`, then it gets a random 256-bit token once. Only its hash is stored, and the screen becomes PAIRED.
- Given a second device enters the same code, then the first device's token stops working (last pairing wins).
- Given a regenerated code (F-18), then the old token stops working.
- Given wrong codes, then each gets the same generic error, and after 10 attempts a minute from one IP the response is 429.
- Given a device token, then it works only on `/v1/player/**`, and admin endpoints reject it with 401.
- Given any pairing request, then neither the code nor the token appears in logs.

## Tasks

- [ ] Separate security filter chain for device tokens
- [ ] Pair endpoint, token hashing, state changes
- [ ] In-memory rate limiter on pairing

## Tests

Last pairing wins, revoked token after regenerate, token scope (admin endpoints → 401), rate limit (429), log masking.

## Learning focus

A second Spring Security filter chain, hashing tokens, rate limiting.
