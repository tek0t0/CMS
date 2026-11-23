# F-01 Spike: Real TV check

| | |
| --- | --- |
| **Status** | In progress |
| **Milestone** | M0 Walking skeleton |
| **Type** | Spike, time-boxed to 1 hour on the home TV |
| **Priority** | Must |
| **Estimate** | 1 h |
| **Depends on** | none (the test page goes on any static HTTPS host, for example Cloudflare Pages) |
| **Unblocks** | F-22 to F-26; the player framework choice (ADR-007) |
| **Branch** | `chore/f-01-tv-check` (only for the test page) |
| **Location** | `spikes/tv-check/` (committed, so the same page can be reused on the pilot customer's TVs) |

## Goal

Find out early whether a real smart TV (the developer's home TV) can run the player in its built-in browser, or whether screens need a kiosk device. This is the biggest technical risk (overview risk #1, "TV browsers may be too limited"). Customers will use many TV brands; the customer pilot after the MVP adds more models.

## Decisions that apply

- Q1 is open until this spike: TV model, whether the built-in browser opens normal sites, Wi-Fi or Ethernet. If the TV fails, the fallback is a kiosk device per screen (streaming stick, mini PC or Raspberry Pi, roughly 30-100 EUR each, unverified).
- ADR-007: React by default; Preact if the bundle or browser is too weak; plain TypeScript for very weak TVs.

## What to check

The 1 hour box covers the active checks. The screensaver check runs in the background by leaving the page open.

- [ ] Build a small static test page in `spikes/tv-check/` and host it on any HTTPS static host (for example Cloudflare Pages or GitHub Pages)
- [ ] HTTPS opens without certificate errors (old TV browsers may lack current root certificates). If this fails, nothing else matters
- [ ] TV model, browser user-agent string; network (Wi-Fi or Ethernet)
- [ ] JavaScript level: `fetch`, `Promise`, `async`/`await`, ES modules (input for ADR-007: React, Preact or plain TypeScript)
- [ ] Fullscreen
- [ ] Can the TV rotate its browser output by itself (portrait mounting), or must the player rotate (screen `rotation`)? Is CSS `transform: rotate(90deg)` smooth enough?
- [ ] Service worker support
- [ ] Local storage, and how much browser storage is available (`navigator.storage.estimate()` if present; browser storage is too small for the offline cache)
- [ ] JPEG and PNG display
- [ ] MP4 (H.264 + AAC) playback
- [ ] Video autoplay without user interaction, muted and unmuted
- [ ] Typing a 6-character code into an input with the TV remote (pairing screen)
- [ ] Device clock: how far `Date.now()` is from real time (how much the clock offset matters)
- [ ] Power cycle: after switching the TV off and on, does the browser reopen the page or go to the home screen?
- [ ] Screensaver or "leave the page" behaviour after an hour

## Test page

`spikes/tv-check/` (ES5 on purpose, no build step): `index.html`, `app.js`, `sw.js`, `_headers` (no-cache on Cloudflare Pages). It shows a diagnostics table, a log kept across reloads (power cycle and screensaver checks), and remote-friendly test buttons. Test media goes into `spikes/tv-check/media/`:

| File | Purpose |
| --- | --- |
| `test.jpg` | 1920x1080 landscape JPEG, baseline display |
| `test.png` | 1920x1080 PNG with a transparent area |
| `test-portrait.jpg` | 1080x1920 JPEG, letterboxing (fit/contain) and rotation |
| `test-large.jpg` | about 8-10 MB JPEG near the Free plan limit, decode time and memory. Not committed (git-ignored); put any 8-10 MB JPEG here before uploading to the host |
| `test.mp4` | 10 s, 1920x1080, H.264 (main or high profile), AAC, `+faststart`, under 3 MB |

Offline check: register the service worker, reload once, disconnect the network, reload again.

## Output

A go or no-go note with the TV model, written into Results. If no-go, record the kiosk device choice. F-22 to F-26 read this section.

## Results

_Not run yet._
