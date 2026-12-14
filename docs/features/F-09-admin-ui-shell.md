# F-09 Admin UI shell

| | |
| --- | --- |
| **Status** | Done |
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

- [x] `admin-ui/` app: React + TypeScript + Vite, OIDC client library with silent token renewal and logout
- [x] TypeScript type generation script from `contracts/openapi.yaml`
- [x] API client on the generated types; Problem Details shown as readable messages
- [x] Layout and routes: Media, Playlists, Screens, Settings
- [x] Shared components: status badge, confirmation dialog listing affected items, empty states
- [x] Vitest + React Testing Library, oxlint + Prettier (decided instead of ESLint) (coding standards, Frontend)
- [x] `admin-ui` CI job: lint, type check, tests, build

## Tests

Component tests for the status badge and confirmation dialog; browser check of the login round trip, dark theme and drawer.

### Browser check

Prerequisites: `infra/` stack up, API running (`.\mvnw.cmd spring-boot:run` in `api/`), `npm run dev` in `admin-ui/`.

- [x] Open `http://localhost:5173` logged out: redirect to the Keycloak login page.
- [x] Register a user, verify the email in Mailpit (`http://localhost:8025`), land back in the app on `/media`.
- [x] Header shows the organization ("<name>'s organization"), role badge **Admin** and plan **FREE**; the page is dark.
- [x] DevTools → Application: no access, refresh or ID token in Local Storage or Session Storage.
- [x] Media, Playlists, Screens show an empty state; Settings shows organization, time zone, role and plan.
- [x] Under 1024 px the sidebar is replaced by ☰; the drawer opens, navigates and closes (link, Esc, outside click).
- [x] F5 on `/screens`: back on `/screens` after a quick re-login, no password prompt.
- [x] `/does-not-exist` shows "Page not found" with a link to Media.
- [x] API stopped + F5: a readable error with "Try again"; after starting the API, "Try again" recovers.
- [x] Log out: Keycloak login page; opening the app again asks for the password.

## Learning focus

React + TypeScript setup, OIDC with PKCE in a single-page app, generated API clients.

## Open points

- ~~Choose the OIDC client library and the UI component approach (new dependencies; say why).~~ Decided 2026-12-14: `oidc-client-ts` + `react-oidc-context` (standard OIDC, provider-neutral, in-memory token storage); Tailwind CSS + shadcn/ui (components owned as source in the app). See the Outcome.

## Outcome

Done 2026-12-14 (PR #7). Mode switched from learning to implement at the developer's request (little frontend background); every step was explained for a non-frontend developer and checked in the browser by the developer before the next one. `admin-ui/` is a working app: Keycloak login, the organization from `GET /v1/admin/me` in the header, a dark layout with the four areas, and the shared building blocks the later UI features use.

**What was built**

- App: React 19, TypeScript 5.9 (strict), Vite 8, Tailwind CSS 4, shadcn/ui (preset Nova, Radix, Lucide icons); dark by default (`class="dark"` on `<html>`). Dev server fixed on port 5173 (Keycloak redirects only there), `/v1` proxied to the API, so the API needs no CORS. Node 26 in `.nvmrc`. Commands and rules in `admin-ui/CLAUDE.md`.
- Login (`src/auth/`): one `UserManager` (`oidc-client-ts`) with `react-oidc-context`; Authorization Code + PKCE; tokens in memory only (`InMemoryWebStorage`); silent renewal with the refresh token; `RequireAuth` (library hook `useAutoSignin`) redirects to Keycloak and back to the page that was opened; logout ends the Keycloak session. Settings from `VITE_OIDC_*` in `.env.development`.
- API (`src/api/`): types generated from the contract (`npm run generate:api` → `schema.d.ts`, committed), `openapi-fetch` client with a bearer-token middleware, `call()` → data or `ApiError` (status, `code`, field errors), TanStack Query (`useMe`; no retry on 4xx, one on 5xx/network), `messageFor()` with messages keyed by `ErrorCode`.
- Layout (`src/layout/`, `src/pages/`): React Router 8; sidebar from 1024 px, shadcn `Sheet` drawer below; header with organization, role and plan; Media, Playlists, Screens (empty states), Settings (organization, time zone, role, plan, read-only), 404 page.
- Shared components (`src/components/`): `StatusBadge` (8 statuses, color plus icon), `ConfirmDialog` (lists affected items, async-safe, shows errors), `EmptyState`, `ErrorAlert` (401 offers a new sign-in), `PageHeader`. All texts in `src/strings.ts`.
- Tests: Vitest 5, jsdom, React Testing Library, user-event, jest-dom; 35 tests (ConfirmDialog 6, StatusBadge 17, error messages 10, return path 9).
- CI: job `Admin UI (check, test, build)` (generated types match the contract, lint, type check, format check, tests, build; about 20 s), added to the required checks of "main protection".

**Decisions**

- `oidc-client-ts` over `keycloak-js`: standard OIDC keeps a managed identity provider possible. Tailwind + shadcn/ui chosen by the developer; components are owned source in `src/components/ui`.
- oxlint instead of ESLint: the default of create-vite 9.4; `docs/coding-standards.md` updated. Warnings fail the lint.
- TypeScript 5.9 instead of the template's 7.0: `openapi-typescript` 7.13 crashes on TS 7 (`ts.factory` is gone from the JavaScript API). Revisit when the generator supports TS 7. Recorded in ADR-006.
- Generated types are committed and checked in CI (ADR-006), so a contract change and its UI effect land in one commit.
- Reload re-login through a quick redirect and the Keycloak session cookie, not a hidden iframe: fewer moving parts, no third-party-cookie issues.
- A 401 from the API shows "session expired" with a sign-in button instead of redirecting automatically: a token the API always rejects cannot cause a redirect loop.
- TanStack Query and React Router added in this feature as the base every later screen builds on.
- Own layout instead of shadcn's `sidebar` block (768 px breakpoint, about 8 extra files).
- `StatusBadge` uses a UI status type: EXPIRED is computed in the UI, and F-12 / F-18 map the media and pairing enums onto it when they join the contract.
- `.gitignore` keeps ignoring `.env.*`, with one exception for `admin-ui/.env.development` (public values only).
- The post-login return path accepts only app paths; `//host` and `/\host` (which browsers read as another site) fall back to `/`. The backslash form was found while writing the tests.
- Handover to F-10 (written into its tasks): `.env.production`, static serving with SPA fallback, `/v1` proxied on the admin hostname, production URIs on the Keycloak client.

**Acceptance criteria**

- Logged out → Keycloak and back with Authorization Code + PKCE, token in memory only: browser check (no token in Local or Session Storage); PKCE S256 enforced by the realm client.
- Header shows organization, role and plan, dark by default: browser check, with the organization provisioned by the first `/me` call.
- Under 1024 px the navigation moves into a drawer: browser check.
- Logout ends the Keycloak session, clears the in-memory token, lands on the login page: browser check (opening the app again asks for the password).

**Verified** (2026-12-14, local stack): the browser checklist above, all items, by the developer. Through the Vite proxy without a token, `GET /v1/admin/me` returns 401 `application/problem+json` with `code: UNAUTHENTICATED`. The CI sequence ran from a clean `npm ci`, and the PR's four checks passed.
