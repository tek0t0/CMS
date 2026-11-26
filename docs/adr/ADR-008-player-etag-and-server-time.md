# ADR-008: Player ETag from playlist content, server time from the HTTP `Date` header

| | |
| --- | --- |
| **Status** | Proposed |
| **Date** | 2026-11-26 |
| **Related** | ADR-007 (player), F-21 (player playlist endpoint) |

## Context

Every player polls its playlist regularly. With many screens, most polls find nothing new, so the response should be a cheap `304 Not Modified`.

The player also needs the server time to compute its clock offset, because TV clocks are often wrong and validity windows depend on "now". If the server time were part of the response body, the body would change on every request, the ETag would always differ, and conditional requests would never return 304.

The ETag must also change when something the player shows changes: items, order, durations, validity windows, media status (archived, deleted), the `showWatermark` flag and the screen's `rotation`.

## Decision

- The ETag is a hash of the response body's content only (playlist items, media URLs and status, validity windows, `showWatermark`, `rotation`). It does not include the server time or anything else that changes on every request.
- The server time comes from the standard HTTP `Date` header, which is present on both `200` and `304` responses. The player computes `offset = Date header - device time` on every poll.
- Expired items are not removed by the server, so the passing of time alone does not change the ETag; the player evaluates windows locally (ADR-007).

## Alternatives considered

| Option | Why not |
| --- | --- |
| `serverTime` field in the body | Body changes on every poll, so 304 never happens |
| ETag from the playlist `version` | Misses changes outside the playlist row (media archived or deleted, plan watermark, screen rotation) |
| `Last-Modified` timestamps | Second precision, and the same problem of tracking changes across several tables |
| A separate `/time` endpoint | A second request per poll for something HTTP already provides |
| Server push (WebSocket) | More moving parts; planned later as notification only |

## Consequences

**Positive**

- Unchanged playlists cost one small `304` per poll.
- Server time arrives on every poll at no extra cost.
- Correct by construction: anything the player renders is in the hashed content.

**Negative**

- The `Date` header has one-second precision; enough for validity windows, not for frame-accurate sync across screens.
- Proxies and caches must not rewrite the `Date` header (Caddy forwards it; checked in F-21).
- The server still builds the full response to compute the hash; cheap at MVP scale, but a cached hash may be needed later.
- The player must read the header, and it needs CORS to expose `Date` and `ETag` if the API and player are on different origins.

**Revisit when**

- Building the response per poll becomes measurable load (cache the hash per screen).
- Status changes to Decided when F-21 confirms it on the real TV.
