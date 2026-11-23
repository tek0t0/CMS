# F-10 Spike: Real TV check

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M0 Walking skeleton |
| **Type** | Spike, time-boxed to 1 hour at the bar |
| **Priority** | Must |
| **Estimate** | 1 h |
| **Depends on** | F-08 (to host the test page over HTTPS) |
| **Unblocks** | F-22 to F-26; the player framework choice (ADR-007) |
| **Branch** | `chore/f-10-tv-check` (only for the test page) |

## Goal

Find out early whether the bar's TVs can run the player in their built-in browser, or whether each screen needs a kiosk device. This is the biggest technical risk (R2).

## Decisions that apply

- Q1 is open until this spike: TV models, whether the built-in browser opens normal sites, Wi-Fi or Ethernet. If the TVs fail, budget a kiosk device per screen (streaming stick, mini PC or Raspberry Pi, roughly 30-100 EUR each, unverified).
- ADR-007: React by default; Preact if the bundle or browser is too weak; plain TypeScript for very weak TVs.

## What to check

- [ ] TV models; network (Wi-Fi or Ethernet)
- [ ] Fullscreen
- [ ] Service worker support
- [ ] Local storage, and how much browser storage is available (risk R7)
- [ ] JPEG and PNG display
- [ ] MP4 (H.264 + AAC) playback
- [ ] Screensaver or "leave the page" behaviour after an hour

## Output

A go or no-go note with the TV models, written into Results. If no-go, record the kiosk device choice. F-22 to F-26 read this section.

## Results

_Not run yet._
