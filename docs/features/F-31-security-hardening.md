# F-31 Security hardening

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M4 Offline, media management, security |
| **Type** | Feature |
| **Priority** | Must (image scan: Should) |
| **Estimate** | 6 h |
| **Depends on** | F-10, F-20 |
| **Unblocks** | F-34 |
| **Branch** | `feature/f-31-security-hardening` |

## Goal

*As the product owner, I want the basic attack surface closed before real businesses rely on it.*

## Requirements

- **REQ-055** Rate limits on pairing, signup and upload initiation; codes and tokens never logged.
- **REQ-056** Secure headers, CORS limited to the admin origin, dependency and image scanning.

## Decisions that apply

- In-memory rate limiter, same as F-20.
- Signup protection (brute force, email verification, CAPTCHA) is configured in Keycloak.
- The security checklist: overview, Security and Multi-tenancy.

## Acceptance criteria

- Given upload initiation, then each user is limited (proposed: 30 a minute) and gets 429 above it. Pairing limits come from F-20.
- Given signup and login, then Keycloak brute-force protection and email verification are on.
- Given any response, then HSTS, a content security policy, `X-Content-Type-Options` and `frame-ancestors` are set.
- Given a request to the admin API from any origin other than the admin UI, then CORS rejects it.
- Given a critical vulnerability in a dependency or image, then CI fails.

## Tasks

- [ ] Upload rate limiter; Keycloak realm security settings
- [ ] Security headers for API, admin UI and player
- [ ] CORS per surface (admin origin, player origin)
- [ ] Dependency scan gating; container image scan; secret scanning on the repository
- [ ] Walk through the security checklist in the overview and record the result

## Tests

429 above the upload limit; headers present; CORS rejects a foreign origin; CI fails on a known-vulnerable dependency.

## Learning focus

CORS and security headers, dependency and image scanning.
