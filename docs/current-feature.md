# Current Feature

The one feature in progress. Its full spec lives in `docs/features/`; the workflow is in `docs/ai-interaction.md`. `Mode:` is `learning` (developer implements, assistant reviews) or `implement` (assistant writes the code).

## Now

**F-09 Admin UI shell** · [spec](features/F-09-admin-ui-shell.md)

Mode: implement
Branch: `feature/f-09-admin-ui-shell`
Started: 2026-12-14

### Goal

As an operator, I want to log in and see my organization in a dark interface, so that I can work comfortably in dim locations such as bars and restaurants.

### Acceptance criteria

- Given I am logged out, when I open the admin UI, then I am sent to Keycloak and back with Authorization Code + PKCE, and the token stays in memory only.
- Given I am logged in, then the header shows my organization, role and plan, and the theme is dark by default.
- Given a viewport under 1024 px, then navigation moves into a drawer.
- Given I log out, then the Keycloak session ends, the in-memory token is cleared and I land on the login page.

### Tasks

- [x] `admin-ui/` app: React + TypeScript + Vite, OIDC client library with silent token renewal and logout
- [x] TypeScript type generation script from `contracts/openapi.yaml`
- [x] API client on the generated types; Problem Details shown as readable messages
- [x] Layout and routes: Media, Playlists, Screens, Settings
- [x] Shared components: status badge, confirmation dialog listing affected items, empty states
- [x] Vitest + React Testing Library, oxlint + Prettier (coding standards, Frontend)
- [x] `admin-ui` CI job: lint, type check, tests, build

### Decisions and notes

- Mode switched to `implement` (2026-12-14): the developer has little frontend background, so the assistant builds the admin UI and explains each step (what and why) for a non-frontend developer.
- No further UI design detail is needed for F-09: the shell follows the overview's UI/UX direction (dark default, sidebar ≥ 1024 px, drawer below, Media / Playlists / Screens / Settings, header with organization, role and plan). Screen-level designs come before F-13, F-14/F-16 and F-18, optionally as a clickable prototype.
- OIDC client: `oidc-client-ts` with `react-oidc-context`. Standard OIDC, not tied to Keycloak, so a managed identity provider stays possible. Tokens are kept in memory (`InMemoryWebStorage`), never in `localStorage`.
- UI components: Tailwind CSS + shadcn/ui. Components are copied into `admin-ui/src/components/ui` as source and owned by the app; dark theme through the `dark` class by default.
- Linting: oxlint instead of ESLint (decided 2026-12-14). create-vite 9.4 ships it by default; `docs/coding-standards.md` updated. Prettier for formatting. Warnings fail the lint (`--deny-warnings`); `react/only-export-components` is off for the generated `src/components/ui/**`.
- TypeScript 5.9, not the template's 7.0 (decided 2026-12-14): `openapi-typescript` 7.13 (latest) uses the TypeScript compiler API (`ts.factory`), which TS 7 no longer exposes from JavaScript; tested, it crashes. Revisit when the generator supports TS 7.
- API types: `npm run generate:api` writes `src/api/schema.d.ts` from the contract. The file is committed (contract change and UI type change land in one commit); CI will fail if it is out of date. Short aliases in `src/api/types.ts`.
- Stack as scaffolded: React 19, TypeScript 5.9, Vite 8, Tailwind CSS 4, shadcn/ui (preset Nova, Radix primitives, Lucide icons, Geist font, `cn` for class merging). Node pinned to 26 in `admin-ui/.nvmrc`.
- Login (step 3): one `UserManager` in `src/auth/userManager.ts`, created outside React so the API client can read the token. `userStore` is `InMemoryWebStorage`; only the short-lived PKCE verifier and state sit in `sessionStorage` during the redirect (library default, needed to survive it). `RequireAuth` uses the library's `useAutoSignin`: no user means a redirect to Keycloak, and after a reload the Keycloak session cookie signs the user in again without a password (a quick redirect instead of a hidden iframe: fewer moving parts, no third-party-cookie issues). Silent renewal uses the refresh token. The return path after login is validated (`/...` only, no `//`) against open redirects. OIDC settings come from `VITE_OIDC_*` in `.env.development`; production values come with F-10.
- API client (step 4): `openapi-fetch` (typed `fetch` on the generated `paths`, ~6 kB, no runtime code generation) with a middleware that adds the bearer token from the `UserManager`. `call()` turns its `{ data, error }` result into "data or throw `ApiError`" (status, `code`, field errors; status 0 = network failure). TanStack Query for server state (loading/error/cache, deduplication; no retries on 4xx, one on 5xx/network). A 401 shows "session expired" with a sign-in button instead of redirecting automatically, so a misconfigured token can never cause a redirect loop.
- Layout (step 5): `react-router` 8 in declarative mode (`BrowserRouter` + `Routes`), mounted inside `RequireAuth`, so it only starts after the sign-in callback has restored the original path. Own layout instead of shadcn's `sidebar` block (that block hard-codes a 768 px mobile breakpoint and brings about 8 extra files): `<aside>` from Tailwind's `lg` (1024 px), shadcn `Sheet` as the drawer below it, one shared `Navigation` component for both. If `/me` fails, the pages are replaced by the error, because there is no organization to work in. Settings shows organization, time zone, role and plan read-only. For F-10: deep links (`/screens`) need an SPA fallback in Caddy (`try_files {path} /index.html`); Vite's dev server already does this.
- Shared components (step 6): `StatusBadge` (READY, PENDING, FAILED, ARCHIVED, EXPIRED, PAIRED, UNPAIRED, REVOKED; color plus icon, never color alone). Its `Status` type is a UI type on purpose: EXPIRED is computed in the UI, and the media and pairing enums join the contract in F-12 / F-18, which map them onto it. `ConfirmDialog` (shadcn AlertDialog) lists affected items, stays open and disabled while an async `onConfirm` runs, and shows the error if it fails. `EmptyState` on Media, Playlists and Screens; `PageHeader` for page titles.
- Tests: Vitest 5 + jsdom + React Testing Library + user-event + jest-dom matchers; files `*.test.ts(x)` next to the code; `npm test`. 35 tests: status badge, confirmation dialog, error messages, return-path validation. A mutation check (removing the backslash guard) made exactly the matching test fail.
- Security fix found while testing: the post-login return path also rejects `/\evil.example`, which browsers treat like `//evil.example`. `returnPathFrom` moved to `src/auth/returnPath.ts` so it can be tested without creating the OIDC client.
- CI (step 7): job `Admin UI (check, test, build)` (Node from `.nvmrc`, npm cache, `npm ci`, contract-types check via `git diff --exit-code`, lint, typecheck, format:check, test, build); about 20 s. Added to the required checks of the ruleset "main protection" on 2026-12-14 (now four: `API (verify)`, `Contract (lint)`, `Admin UI (check, test, build)`, `Dependencies (submit + review)`). npm dependencies need no submission step: GitHub reads `package-lock.json` directly.
- UI strings live in `src/strings.ts` (Bulgarian later). Error messages are keyed by `ErrorCode` with `satisfies Record<ErrorCode, string>`: a new code in the contract fails the type check until it has a message.
- Local API calls go through the Vite dev server proxy (`/v1` → `http://localhost:8080`), so the API needs no CORS. In production Caddy serves UI and API from one origin (F-10).
- The Keycloak `admin-ui` client already fits: public client, PKCE S256, redirect and post-logout URIs for `http://localhost:5173/*`.

## Next

F-10 Demo deployment (depends on F-06 and F-09). Features run in ID order (F-01 to F-34); see `docs/features/README.md`.

Carried over from F-01, before the customer pilot: autostart after a power cut on the TV (try Fully Kiosk Browser first), plus autoplay, storage quota, user agent and screensaver checks. See the F-01 Outcome.

## History

- **Project setup / restructuring** (done): monorepo layout (`api/`, `docs/`; other app folders are created when their first slice starts); backend skeleton with Spring Boot, Java 21, Maven wrapper and Actuator health (`/actuator/health`).
- **F-01 Spike: Real TV check** (done, 2026-11-25): GO for the Demo MVP; the Sony Bravia (Android TV 12) runs the player in Signital Player Browser (modern JS, service worker, images, rotation, H.264 video), but nothing autostarts after a power cut, which must be solved before the pilot. [spec](features/F-01-spike-real-tv-check.md)
- **F-02 Build tooling and platform upgrade** (done, 2026-11-25): backend renamed to `io.github.tek0t0:signage-api` and moved to Java 25 and Spring Boot 4.2.0 with virtual threads, Spotless with Palantir Java Format, unit and integration tests split between Surefire and Failsafe, and LF line endings via `.gitattributes`. [spec](features/F-02-build-tooling-and-platform-upgrade.md)
- **F-03 Spike: R2 presigned PUT** (done, 2026-11-25): GO; browser uploads with presigned PUT work on an EU-jurisdiction R2 bucket, including parallel uploads, with 10 quirks recorded for F-12 (jurisdiction in the endpoint, signed headers must be CORS-allowed, verbose R2 errors, MinIO allows all CORS origins). [spec](features/F-03-spike-r2-presigned-put.md)
- **F-04 ADR baseline** (done, 2026-11-26): `docs/adr/` with a template, ADR-001 to ADR-009 and an index, linked from the README; ADR-007 Decided (React), ADR-005 counter mechanism proposed until F-11, ADR-008 Proposed until F-21. [spec](features/F-04-adr-baseline.md)
- **F-05 Local environment and schema baseline** (done, 2026-12-02): Docker Compose stack in `infra/` (PostgreSQL, SeaweedFS with an access-rule health check, Keycloak 8180 with the `signage` realm imported from JSON, Mailpit), JPA and Flyway in `api/` with `V1__init.sql` and the FREE plan seed, `local`/`prod` profiles and Testcontainers integration tests. [spec](features/F-05-local-environment-and-schema.md)
- **F-06 CI pipeline** (done, 2026-12-02): GitHub Actions on every PR into `main` (`./mvnw verify` with Testcontainers and Spotless; Maven dependency submission plus dependency review), Dependabot and secret scanning on, repository public, ruleset "main protection" (PR plus both checks required, proven with a failing-test PR), CI badge in the README. [spec](features/F-06-ci-pipeline.md)
- **F-07 API foundation** (done, 2026-12-03): OpenAPI 3.0.3 contract skeleton with a Redocly lint job, Problem Details error handling with stable codes, contract validation of test responses, `Clock`, pagination capped at 100, request IDs, JSON logs in prod, a no-secrets-in-logs guard and Spring Modulith boundary checks. [spec](features/F-07-api-foundation.md)
- **F-08 Authentication, tenancy and organization provisioning** (done, 2026-12-04): stateless JWT resource server (Keycloak issuer, audience `signage-api`), roles from our `membership` table with `ORG_ADMIN > OPERATOR > VIEWER` (`EDITOR` renamed to `OPERATOR`, which now owns screens and pairing; `VIEWER` dormant), idempotent first-login provisioning through `GET /v1/admin/me`, 401/403 as Problem Details, `CurrentTenant`, ArchUnit tenant rule and the two-organization `TenantFixture`; the cross-tenant 404 test moved to F-12. [spec](features/F-08-auth-tenancy-provisioning.md)
