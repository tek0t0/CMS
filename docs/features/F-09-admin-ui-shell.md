# F-09 Admin UI shell

| | |
| --- | --- |
| **Status** | In progress |
| **Milestone** | M0 Walking skeleton |
| **Type** | Feature |
| **Priority** | Must |
| **Estimate** | 6 h |
| **Depends on** | F-08 |
| **Unblocks** | F-10 and every feature with admin UI work |
| **Branch** | `feature/f-09-admin-ui-shell` |

## Goal

*As an operator, I want to log in and see my organization in a dark interface, so that I can work comfortably in dim locations such as bars and restaurants.*

## Requirements

- **REQ-003** OIDC login with Authorization Code + PKCE in the admin UI.
- **REQ-053** TypeScript types generated from the contract.
- **REQ-058** Dark mode by default; confirm destructive actions; clear status badges.

## Decisions that apply

- English only, strings in one place: overview, UI/UX Guidelines.
- React + TypeScript (strict) with Vite; API types generated from `contracts/openapi.yaml`, never written by hand. No imports from other apps.
- The token stays in memory only.

## Acceptance criteria

- Given I am logged out, when I open the admin UI, then I am sent to Keycloak and back with Authorization Code + PKCE, and the token stays in memory only.
- Given I am logged in, then the header shows my organization, role and plan, and the theme is dark by default.
- Given a viewport under 1024 px, then navigation moves into a drawer.
- Given I log out, then the Keycloak session ends, the in-memory token is cleared and I land on the login page.

## Tasks

- [ ] `admin-ui/` app: React + TypeScript + Vite, OIDC client library with silent token renewal and logout
- [ ] TypeScript type generation script from `contracts/openapi.yaml`
- [ ] API client on the generated types; Problem Details shown as readable messages
- [ ] Layout and routes: Media, Playlists, Screens, Settings
- [ ] Shared components: status badge, confirmation dialog listing affected items, empty states
- [ ] Vitest + React Testing Library, ESLint + Prettier (coding standards, Frontend)
- [ ] `admin-ui` CI job: lint, type check, tests, build

## Tests

Component tests for the status badge and confirmation dialog; browser check of the login round trip, dark theme and drawer.

### Browser check

Prerequisites: `infra/` stack up, API running (`.\mvnw.cmd spring-boot:run` in `api/`), `npm run dev` in `admin-ui/`.

- [ ] Open `http://localhost:5173` logged out: redirect to the Keycloak login page.
- [ ] Register a user, verify the email in Mailpit (`http://localhost:8025`), land back in the app on `/media`.
- [ ] Header shows the organization ("<name>'s organization"), role badge **Admin** and plan **FREE**; the page is dark.
- [ ] DevTools → Application: no access, refresh or ID token in Local Storage or Session Storage.
- [ ] Media, Playlists, Screens show an empty state; Settings shows organization, time zone, role and plan.
- [ ] Under 1024 px the sidebar is replaced by ☰; the drawer opens, navigates and closes (link, Esc, outside click).
- [ ] F5 on `/screens`: back on `/screens` after a quick re-login, no password prompt.
- [ ] `/does-not-exist` shows "Page not found" with a link to Media.
- [ ] API stopped + F5: a readable error with "Try again"; after starting the API, "Try again" recovers.
- [ ] Log out: Keycloak login page; opening the app again asks for the password.

## Learning focus

React + TypeScript setup, OIDC with PKCE in a single-page app, generated API clients.

## Open points

- ~~Choose the OIDC client library and the UI component approach (new dependencies; say why).~~ Decided 2026-12-14: `oidc-client-ts` + `react-oidc-context` (standard OIDC, provider-neutral, in-memory token storage); Tailwind CSS + shadcn/ui (components owned as source in the app). See `docs/current-feature.md`.
