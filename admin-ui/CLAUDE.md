# CLAUDE.md (admin-ui)

Admin web app of Lumavo (digital signage CMS): operators log in, manage media, playlists and screens. See the root `CLAUDE.md` and `docs/project-overview.md` for the product context.

## Commands

Run from the `admin-ui/` folder. Node version: `.nvmrc` (26).

```powershell
npm install                # first time, or after package.json changes
npm run dev                # dev server on http://localhost:5173 (port is fixed: Keycloak redirects only there)
npm run generate:api       # regenerate src/api/schema.d.ts after a change to contracts/openapi.yaml; commit the result
npm test                   # Vitest, once           npm run test:watch   # rerun on save
npm run lint               # oxlint, warnings fail
npm run typecheck          # tsc -b
npm run format             # Prettier, fix          npm run format:check # check only
npm run build              # type check + production bundle into dist/
npx shadcn@latest add <component>   # copy a shadcn/ui component into src/components/ui
```

- `npm run dev` needs the `infra/` stack (Keycloak on 8180) and, for API calls, the API on 8080. `/v1/**` is proxied to the API, so the API needs no CORS.
- Stop `npm run dev` before `npm ci` on Windows: the running server locks native files in `node_modules`.
- CI (`Admin UI (check, test, build)`) runs `npm ci`, checks that `src/api/schema.d.ts` matches the contract, then lint, type check, format check, tests and build.

## Stack

React 19, TypeScript 5.9 (strict; not 7 until `openapi-typescript` supports it), Vite 8, Tailwind CSS 4, shadcn/ui (Radix, Lucide icons), React Router 8, TanStack Query, `openapi-fetch`, `oidc-client-ts` + `react-oidc-context`. Tests: Vitest, jsdom, React Testing Library, user-event, jest-dom.

## Structure

```
src/
  main.tsx          AuthProvider -> QueryClientProvider -> RequireAuth -> App
  App.tsx           routes; every page renders inside layout/AppLayout
  strings.ts        every user-visible text (Bulgarian later)
  api/              schema.d.ts (generated), types.ts (aliases), client.ts, ApiError.ts, queryClient.ts, use*.ts hooks
  auth/             userManager.ts (OIDC client), RequireAuth.tsx, returnPath.ts
  layout/           AppLayout (sidebar >= 1024 px, drawer below, header), Navigation
  pages/            one component per route
  components/       shared app components (StatusBadge, ConfirmDialog, EmptyState, ErrorAlert, PageHeader)
  components/ui/    shadcn/ui source; owned by us, but prefer re-adding over hand edits
  test/setup.ts     Vitest setup
```

## Rules

- API types come only from `contracts/openapi.yaml` (`npm run generate:api`); never write them by hand. Contract change first, then regenerate, in the same commit.
- Call the API through `api` + `call()` from `src/api/client.ts` inside a TanStack Query hook (`useQuery` / `useMutation`); show failures with `ErrorAlert` or `messageFor(error)`. Never read or store tokens elsewhere: the client adds the bearer token.
- Tokens stay in memory (`InMemoryWebStorage`); never put them in `localStorage` or `sessionStorage`.
- No user-visible text in components: add it to `src/strings.ts`. Lookups keyed by a contract enum use `satisfies Record<Enum, string>`, so a new enum value fails the type check.
- Dark theme by default (`class="dark"` on `<html>`); use the theme colors (`bg-background`, `text-muted-foreground`, ...), not fixed colors, except status tones in `StatusBadge`.
- Destructive actions go through `ConfirmDialog`, listing the affected items. Lists show `EmptyState` when empty, a loading state while pending, and `ErrorAlert` on failure.
- Status badges always pair color with an icon.
- Imports use the `@/` alias (`@/components/...`). Nothing imports from other apps (`api/`, `player-ui/`).
- Tests sit next to the code (`Foo.test.tsx`), find elements by role and label as a user would, and test behavior, not internals.
