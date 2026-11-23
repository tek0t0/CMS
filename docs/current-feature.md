# Current Feature

The one feature in progress. Its full spec lives in `docs/features/`; the workflow is in `docs/ai-interaction.md`. `Mode:` is `learning` (developer implements, assistant reviews) or `implement` (assistant writes the code).

## Now

**F-01 Spike: Real TV check (home TV)** · [spec](features/F-01-spike-real-tv-check.md)

Mode: learning
Branch: `chore/f-01-tv-check`
Started: 2026-11-23

### Goal

Find out early whether a real smart TV (the developer's home TV) can run the player in its built-in browser, or whether screens need a kiosk device. This is the biggest technical risk. Time-boxed to 1 hour on the TV.

### Acceptance criteria

- A go or no-go note with the TV model is written into the Results section of the feature file.
- If no-go, the kiosk device choice is recorded there.
- F-22 to F-26 and ADR-007 (player framework) can read their inputs from Results.

### Tasks

- [ ] Build a small static test page in `spikes/tv-check/` and host it on any HTTPS static host (Cloudflare Pages or GitHub Pages)
- [ ] HTTPS opens without certificate errors
- [ ] TV model, user-agent string; network (Wi-Fi or Ethernet)
- [ ] JavaScript level: `fetch`, `Promise`, `async`/`await`, ES modules
- [ ] Fullscreen
- [ ] TV rotates its browser output by itself, or the player must rotate; CSS `rotate(90deg)` smooth enough?
- [ ] Service worker support
- [ ] Local storage and available browser storage
- [ ] JPEG and PNG display
- [ ] MP4 (H.264 + AAC) playback
- [ ] Video autoplay without interaction, muted and unmuted
- [ ] Typing a 6-character code with the TV remote
- [ ] Device clock drift vs real time
- [ ] Power cycle: page reopens or browser goes to home screen?
- [ ] Screensaver or "leave the page" behaviour after an hour (runs in background)
- [ ] Write the go / no-go note into Results

### Decisions and notes

- 2026-11-23: Test page is committed under `spikes/tv-check/` so it can be reused on the pilot customer's TVs.
- 2026-11-23: Added checks to the spec: HTTPS/certificates, user agent and JS level, video autoplay, remote input, clock drift, power cycle, CSS rotation. Risk references now point to the overview's risk table.
- 1 h time box covers the active checks; the screensaver check runs in the background.
- 2026-11-23: Test page written by the assistant (implement mode for this task, at the developer's request: the spike page is not a learning focus). Media files are added by the developer.
- 2026-11-23: Folder per feature rejected (too much structure). Feature specs stay single `.md` files; observations and results go into the feature file, spike code into `spikes/`.

## Next

F-02 Build tooling and platform upgrade. Features run in ID order (F-01 to F-34); see `docs/features/README.md`.

## History

- **Project setup / restructuring** (done): monorepo layout (`api/`, `docs/`; other app folders are created when their first slice starts); backend skeleton with Spring Boot, Java 21, Maven wrapper and Actuator health (`/actuator/health`).
