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

## Output

A go or no-go note with the TV model, written into Results. If no-go, record the kiosk device choice. F-22 to F-26 read this section.

## Results

_Not run yet._
