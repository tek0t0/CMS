# ADR-007: Player as a separate lightweight React app

| | |
| --- | --- |
| **Status** | Decided |
| **Date** | 2026-11-26 |
| **Related** | F-01 (real TV check), F-22 (pairing), F-24 (renderer), F-25 (offline), ADR-008 (ETag), F-21 (player playlist endpoint) |

## Context

The player runs in TV browsers, mini PCs and Raspberry Pis, often on unreliable Wi-Fi, for days without interaction. Weak TV browsers were the biggest technical risk. A bright error page or a blank screen in a bar is the failure we most want to avoid.

The player has a narrow job: pair once with a code, fetch the assigned playlist, play it, and keep playing when offline. It must never talk to the identity provider.

The F-01 spike on the developer's Sony Bravia (Android TV 12) showed that a capable browser app supports ES modules, async/await, service workers, the Cache API and IndexedDB, and plays H.264 video. The viewport is 1280 x 720 CSS px at pixel ratio 1.5. After standby the page reloads, so the player must start cold from the stored device token without clicks.

## Decision

- The player is its own app (`player-ui/`), separate from the admin UI, with no shared code imports.
- Built with React + TypeScript (Vite). F-01 showed the browser is capable, so Preact or plain TypeScript is not needed.
- It authenticates with a long-lived device token from pairing (stored in `localStorage`; the server keeps only a hash).
- It polls `GET /v1/player/playlist` with `ETag` / `If-None-Match` (see ADR-008).
- Validity windows are evaluated locally with a clock offset from server time, so a wrong TV clock or a network outage does not break expiry.
- Offline caching with a service worker: app shell, last playlist response and all referenced media. Unreferenced files are deleted.
- Few dependencies, fit/contain rendering, dark low-brightness fallback, watermark drawn by the player, periodic self-reload.

## Alternatives considered

| Option | Why not |
| --- | --- |
| One app for admin and player | The player would carry the admin bundle and its dependencies to weak devices |
| Preact + TypeScript | Smaller bundle, but not needed after F-01; React keeps one toolset across both UIs |
| Plain TypeScript | Smallest and most predictable, but more hand-written state and rendering code; reserved for very weak TVs |
| Native TV apps | One app per platform, store reviews; out of scope for the MVP |
| Server-side validity only (server filters items) | The player would need the network to notice expiry; offline playback would show expired content |

## Consequences

**Positive**

- Same skills and tooling as the admin UI.
- Keeps playing on bad networks and with wrong TV clocks.
- Device tokens limit the player to its own playlist and media.

**Negative**

- React adds bundle weight compared with Preact or plain TypeScript; the bundle size must be watched.
- Validity logic exists on the player; the server must send everything needed (windows, status, server time) and the rules must match the server's definition.
- Autostart after a power cut is not solved by the browser; it needs a start-on-boot browser such as Fully Kiosk Browser before the pilot.
- Behavior differs between TV browser apps; the docs must name a tested browser per platform.

**Revisit when**

- A target device turns out too weak for the React bundle (switch to Preact).
