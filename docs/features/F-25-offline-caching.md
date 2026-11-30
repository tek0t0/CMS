# F-25 Offline caching

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M4 Offline, media management, security |
| **Type** | Feature (player) |
| **Priority** | Must |
| **Estimate** | 6 h |
| **Depends on** | F-24 |
| **Unblocks** | F-26 |
| **Branch** | `feature/f-25-offline-caching` |

## Goal

*As a business owner, I want screens to keep playing when the Wi-Fi drops, so that my location never shows an error.*

## Requirements

- **REQ-050** Offline caching with a service worker.

## Decisions that apply

- Caching scope: overview, Features E (app shell, last playlist response, every referenced media file; online-only fallback without service worker support).
- Media URLs are immutable per key, so cache-first is safe.
- Media comes from another origin (R2, SeaweedFS locally). Their CORS rule allows `GET` from the player origin (set in F-03 and F-05), and the player fetches media in CORS mode. Otherwise cached responses are "opaque", and Chrome counts each one as about 7 MB of storage quota (risk R7).
- Use the service worker findings in F-01 (Results).

## Acceptance criteria

- Given the network drops, then the player keeps playing the cached playlist and keeps evaluating windows with the last known offset.
- Given the TV restarts while offline, then the app, the last playlist and its media all load from cache.
- Given the browser has no service worker support, then the player still works online and keeps content in memory.

## Tasks

- [ ] Service worker: app shell precache
- [ ] Cache-first for media, fetched in CORS mode (no opaque responses); last playlist response cached
- [ ] Start-up from cache when offline
- [ ] Automated offline test in a headless browser

## Tests

Headless-browser offline test (network off, reload); manual check on the home TV.

## Learning focus

Service workers and the Cache API.
