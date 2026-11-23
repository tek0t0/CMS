# F-01 Spike: Real TV check

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M0 Walking skeleton |
| **Type** | Spike, time-boxed to 1 hour on the home TV |
| **Priority** | Must |
| **Estimate** | 1 h |
| **Depends on** | none (the test page goes on any static HTTPS host, for example Cloudflare Pages) |
| **Unblocks** | F-22 to F-26; the player framework choice (ADR-007) |
| **Branch** | `chore/f-01-tv-check` (only for the test page) |

## Goal

Find out early whether a real smart TV (the developer's home TV) can run the player in its built-in browser, or whether screens need a kiosk device. This is the biggest technical risk (R2). Customers will use many TV brands; the customer pilot after the MVP adds more models.

## Decisions that apply

- Q1 is open until this spike: TV model, whether the built-in browser opens normal sites, Wi-Fi or Ethernet. If the TV fails, the fallback is a kiosk device per screen (streaming stick, mini PC or Raspberry Pi, roughly 30-100 EUR each, unverified).
- ADR-007: React by default; Preact if the bundle or browser is too weak; plain TypeScript for very weak TVs.

## What to check

- [ ] Build a small static test page and host it on any HTTPS static host (for example Cloudflare Pages)
- [ ] TV model; network (Wi-Fi or Ethernet)
- [ ] Fullscreen
- [ ] Can the TV rotate its browser output by itself (portrait mounting), or must the player rotate (screen `rotation`)?
- [ ] Service worker support
- [ ] Local storage, and how much browser storage is available (risk R7)
- [ ] JPEG and PNG display
- [ ] MP4 (H.264 + AAC) playback
- [ ] Screensaver or "leave the page" behaviour after an hour

## Output

A go or no-go note with the TV model, written into Results. If no-go, record the kiosk device choice. F-22 to F-26 read this section.

## Results

_Not run yet._
