# F-26 Prefetch, eviction and nightly reload

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M4 Offline, media management, security |
| **Type** | Feature (player) |
| **Priority** | Must |
| **Estimate** | 4 h |
| **Depends on** | F-25 |
| **Unblocks** | F-34 |
| **Branch** | `feature/f-26-prefetch-eviction` |

## Goal

*As a business owner, I want new content to switch in cleanly and the TVs to stay healthy for weeks, so that nobody has to touch them.*

## Requirements

- **REQ-050** Offline caching: unreferenced files are removed.
- **REQ-051** Periodic self-reload (nightly) to avoid memory leaks.

## Decisions that apply

- Caching scope: overview, Features E.
- Risk R7: TV browser storage may be small; the FREE plan caps storage at 500 MB.

## Acceptance criteria

- Given a new playlist, then its media is downloaded before the switch, and files no longer referenced are removed from the cache.
- Given the browser's storage limit is reached, then the player keeps playing what it has and logs the problem, without a blank screen.
- Given 05:00 in the organization time zone (proposed; most bars, shops and malls are closed then), then the player reloads itself. Configurable reload time comes with screen schedules (post-MVP).

## Tasks

- [ ] Prefetch before switch
- [ ] Evict unreferenced files; handle storage limits
- [ ] Nightly reload
- [ ] Manual test script for the home TV (unplug, restart offline, new playlist)

## Tests

Unit tests for the prefetch and eviction decisions; manual TV script. M4 exit check (with F-27 to F-31): unplug the network and the player keeps playing.

## Learning focus

Storage limits on weak devices, scheduling in the browser.
