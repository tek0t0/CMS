# F-01 Spike: Real TV check

| | |
| --- | --- |
| **Status** | Done |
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

The 1 hour box covers the active checks. The screensaver check runs in the background by leaving the page open. Unticked items were not run and are carried over (see Outcome).

- [x] Build a small static test page in `spikes/tv-check/` and host it on any HTTPS static host (for example Cloudflare Pages or GitHub Pages)
- [x] HTTPS opens without certificate errors (old TV browsers may lack current root certificates). If this fails, nothing else matters
- [x] TV model and network (Wi-Fi or Ethernet). User-agent string not captured
- [x] JavaScript level: `fetch`, `Promise`, `async`/`await`, ES modules (input for ADR-007: React, Preact or plain TypeScript)
- [x] Fullscreen
- [x] Can the TV rotate its browser output by itself (portrait mounting), or must the player rotate (screen `rotation`)? Is CSS `transform: rotate(90deg)` smooth enough?
- [x] Service worker support (API present; registration and offline reload not run)
- [ ] Local storage, and how much browser storage is available (`navigator.storage.estimate()` if present). localStorage works and persists; quota not captured
- [x] JPEG and PNG display
- [x] MP4 (H.264 + AAC) playback
- [ ] Video autoplay without user interaction, muted and unmuted
- [x] Typing a 6-character code into an input with the TV remote (pairing screen)
- [x] Device clock: how far `Date.now()` is from real time (how much the clock offset matters)
- [x] Power cycle: after switching the TV off and on, does the browser reopen the page or go to the home screen?
- [ ] Screensaver or "leave the page" behaviour after an hour

## Test page

`spikes/tv-check/` (ES5 on purpose, no build step): `index.html`, `app.js`, `sw.js`, `_headers` (no-cache on Cloudflare Pages). It shows a diagnostics table, a log kept across reloads (power cycle and screensaver checks), and remote-friendly test buttons. Test media goes into `spikes/tv-check/media/`:

| File | Purpose |
| --- | --- |
| `test.jpg` | 1920x1080 landscape JPEG, baseline display |
| `test.png` | 1920x1080 PNG with a transparent area |
| `test-portrait.jpg` | 1080x1920 JPEG, letterboxing (fit/contain) and rotation |
| `test-large.jpg` | about 8-10 MB JPEG near the Free plan limit, decode time and memory. Not committed (git-ignored); put any 8-10 MB JPEG here before uploading to the host |
| `test.mp4` | 10 s, 1920x1080, H.264 High profile, AAC 48 kHz, `+faststart`, 2 MB |
| `test-baseline.mp4` | 10 s, 1280x720, H.264 Constrained Baseline, AAC 44.1 kHz, 1.4 MB (most compatible encoding) |

Offline check: register the service worker, reload once, disconnect the network, reload again.

Hosting notes: the dashboard upload created a Cloudflare Worker with static assets (`*.workers.dev`), not a Pages project, and `_headers` failed to upload. Deploy each new version under a new name (`tv-check-112`, `-113`, ...) so the TV never sees a cached copy. Photos of the TV are git-ignored; keep them out of the upload folder, since every uploaded file is public.

## Output

A go or no-go note with the TV model, written into Results. If no-go, record the kiosk device choice. F-22 to F-26 read this section.

## Results

Run on 2026-11-23 on the home TV: **Sony Bravia 4K VH2, 65", Android TV OS 12**, wired Ethernet. Android TV has no built-in general browser, so the results describe the browser app, not the TV.

### Verdict: GO for the Demo MVP

The TV runs the player in a browser app, with no kiosk device needed for the home-TV demo. Condition: a capable browser app (Signital Player Browser works; BrowseHere does not). **Not solved: autostart after a power cut**, required before the customer pilot (see below).

### BrowseHere (rejected)

- With its "auto video detection" on, it takes over `<video>` and plays it in a native external player with its own controls on screen. The page loses control (no overlay, no rotation, controls visible).
- With detection off, video fails to decode: `MediaError` code 3 (`MEDIA_ERR_DECODE`), `play()` rejected with `AbortError`.
- Remote navigation was hard.

### Signital Player Browser (candidate)

| Check | Result |
| --- | --- |
| Network | Ethernet; online |
| HTTPS | opens without certificate errors |
| Viewport | 1280 x 720 CSS px, device pixel ratio 1.5 (renders at 1920 x 1080, not 4K) |
| Time zone | Europe/Sofia (UTC+2) |
| Clock | 1.3-2.1 s behind the server across runs; fine, the clock offset covers it |
| JavaScript | fetch, Promise, arrow functions, classes, async/await, ES modules: all yes |
| CSS | transform, animation, object-fit: all yes |
| Fullscreen API | standard |
| Service worker / Cache API / IndexedDB | supported / yes / yes (registration and offline reload not run) |
| localStorage | write/read ok; persists across reloads and standby |
| JPEG, PNG | display ok (full frame, no overscan, alpha ok); `test.jpg` decoded in 57 ms |
| Rotation | portrait JPEG with CSS rotation 90 degrees ok; animation smooth |
| Video | `canPlayType` "probably" for H.264 base/main/high + AAC. High profile 1080p and Baseline 720p both play inline, with sound |
| Remote | pointer (cursor) mode; typing a 6-character code works |
| Power cycle (remote, standby ~5 s) | browser comes back fullscreen, but the page **reloads** (load counter +1, uptime from 0); localStorage survives |
| Power cycle (mains unplugged ~30 s) | **fails**: Android TV boots to the home screen, nothing starts. Signital has no start-on-boot option |
| Autoplay without interaction | not captured |
| Storage quota | not captured |
| User agent | not captured |
| Screensaver after an hour | not run |

### Open: autostart after a power cut

Required before the customer pilot (bars often switch power off at night), not for the Demo MVP on the home TV. Candidates, in order: a browser with a start-on-boot setting (Fully Kiosk Browser), an autostart helper app that launches the browser at boot, the TV's own professional or startup settings if this model has them, and finally a kiosk device. Later option: a small Android TV app wrapping a WebView with its own boot receiver (post-MVP).

## Outcome

Built `spikes/tv-check/`, an ES5 diagnostics page with remote-friendly tests, a log kept across reloads, a minimal network-first service worker and generated test media (two JPEGs, a PNG with alpha, two MP4 encodings). Ran it on the home Sony Bravia (Android TV 12) in two browser apps.

Decisions and inputs for later features:

- **GO** for the built-in-browser approach for the Demo MVP; no kiosk device for now.
- **Browser app matters more than the TV.** Signital Player Browser works; BrowseHere hijacks or fails video. The player docs should name a tested browser app per platform.
- **ADR-007:** the browser supports modern JS (ES modules, async/await), so React is fine.
- **F-22 (pairing):** the remote works in pointer mode, so the pairing screen is one large, auto-focused input, not arrow-key navigation. After standby the page reloads, so the player must start from a cold reload with the device token from localStorage and no clicks.
- **F-24 (renderer):** the viewport is 1280 x 720 CSS px at pixel ratio 1.5 (1080p physical); 1920 x 1080 is the right image target. CSS rotation is smooth enough for the screen `rotation` setting.
- **F-25 (offline):** service worker, Cache API and IndexedDB are present.
- **Video (post-MVP):** H.264 High profile 1080p plays in a capable browser, so no encoding limit is needed for this TV.

Process notes: the test page lives in `spikes/tv-check/` and was written by the assistant at the developer's request (the spike page is not a learning focus). TV photos stay out of git; results are kept as text here.

Carried over (not run in the spike): autostart after a power cut (must be solved before the pilot), autoplay without interaction, storage quota, user-agent string, screensaver after an hour, offline reload. The offline reload is checked again on the TV in F-25. The rest go into a short session with Fully Kiosk Browser before the pilot.
