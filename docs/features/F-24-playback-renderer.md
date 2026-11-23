# F-24 Playback renderer

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M3 Screens and player |
| **Type** | Feature (player UI) |
| **Priority** | Must |
| **Estimate** | 7 h |
| **Depends on** | F-23 |
| **Unblocks** | F-25 |
| **Branch** | `feature/f-24-playback-renderer` |

## Goal

*As a business owner, I want screens to never show a bright error or a cropped poster, so that the location always looks right.*

## Requirements

- **REQ-047** Fit/contain rendering with letterboxing.
- **REQ-048** Dark, low-brightness fallback when nothing is playable.
- **REQ-049** Watermark drawn by the player when the plan requires it.

## Business rules

- **BR-11** Fit/contain rendering; the fallback is a dark, low-brightness screen.

## Decisions that apply

- The renderer only shows what F-23 returns; it holds no validity logic.
- The watermark is drawn by the player (never baked into files), from `showWatermark`.
- Rotation (overview, Features D): the player turns its whole stage by the screen's `rotation`, then applies fit/contain inside the rotated frame.

## Acceptance criteria

- Given nothing is playable, then a dark, low-brightness fallback shows, with no logos or bright text.
- Given any image, then it is shown whole with black letterboxing, never cropped.
- Given `showWatermark` is true, then a small watermark is drawn in a corner.
- Given a slide change, then the next image is preloaded and there is no white flash.
- Given a new playlist arrives, then it takes over after the current slide (proposed).
- Given a screen with rotation 90 on a landscape browser, then everything (content, fallback, watermark) is turned 90° and a portrait poster fills the rotated frame with fit/contain.
- Given a device was just paired, then a one-time "this side up" test pattern shows for a few seconds, so the installer can check the rotation.
- M3 exit check: pair the home TV with a code, assign a playlist to several screens at once (the home TV plus browser windows as extra screens), and see expired items disappear. Online only.

## Tasks

- [ ] Renderer with preloading and fit/contain
- [ ] Fallback screen and watermark
- [ ] Stage rotation (0, 90, 180, 270) and the "this side up" test pattern after pairing
- [ ] Playlist switch after the current slide
- [ ] 8-hour soak test on the home TV, checking memory

## Tests

Renderer component test (fit/contain, fallback, watermark, each rotation); visual check on the home TV (BR-11); soak test.

## Learning focus

Rendering without flashes, image preloading, long-running browser apps.
