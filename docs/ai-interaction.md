# AI Interaction Guidelines

How Claude Code (or any AI assistant) works in this repository.

## Working Mode

There are two modes:

- **`learning`** (default, see root `CLAUDE.md`): the developer writes the code. The assistant explains the approach, gives pseudo code, waits for the implementation, then reviews it.
- **`implement`**: the assistant writes the code itself, following the same workflow, rules and standards.

How the mode is chosen, highest priority first:

1. **Prompt prefix** for a single task: `[implement] ...` or `[learn] ...` at the start of the message. It applies to that task only.
2. **Slice mode**: the `Mode:` line under "Now" in `docs/current-feature.md`.
3. **Default**: `learning`.

The assistant states the active mode at the start of each task. When it is unclear, it asks.

In both modes the assistant may edit docs, ADRs and `docs/current-feature.md` directly. Running builds and tests, reading code and explaining errors are always fine.

## Workflow

Every feature or fix follows these steps:

1. **Document** - Describe the slice in `docs/current-feature.md`, including its `Mode:`. Read it first and stay inside that slice.
2. **Plan** - For anything non-trivial, propose a short plan and discuss trade-offs before any code. Avoid overengineering.
3. **Branch** - Create a branch: `feature/<name>`, `fix/<name>`, `chore/<name>`.
4. **Contract** - If the API changes, update `contracts/openapi.yaml` first, then the backend and the frontends (ideally in the same commit).
5. **Implement** - In small steps: one change, run the tests, review, continue. In `learning` mode the assistant gives the approach and pseudo code and the developer implements; in `implement` mode the assistant writes the code.
6. **Test** - Each slice ships with its tests (every business rule has at least one). Build and tests must pass: `.\mvnw.cmd test` in `api/` (see `api/CLAUDE.md`), `npm run build` for the UIs once they exist. UI work also gets a check in the browser.
7. **Iterate** - Adjust until it works and the review is clean.
8. **Commit** - Only after build and tests pass, and only when asked.
9. **Merge** - Ask before merging to `main`.
10. **Delete branch** - Ask before deleting the branch after the merge.
11. **Close** - Check the Definition of Done in `coding-standards.md`, then mark the slice as completed in `docs/current-feature.md` and move it to its History.

## Rules

- Follow `coding-standards.md` and the app's own `CLAUDE.md`.
- Don't add features that are not in the project spec. Ask before expanding scope.
- Ask before large refactors or architectural changes.
- Never touch the database schema by hand; always add a Flyway migration.
- Never take the tenant from request input.
- Never commit secrets.
- Never delete files without asking first.
- Don't add dependencies or new tools without saying why.
- If tests fail, report the failure honestly with the output. Never weaken or skip tests to make them pass.

## Commits

- Never commit or push without being asked, and never while the build or tests fail.
- Conventional commit messages (`feat:`, `fix:`, `chore:`, `test:`, `docs:`, `refactor:`).
- One feature or fix per commit.
- Never put "Generated with Claude", `Co-Authored-By: Claude` or similar attribution in commit messages.

## Code Changes

- Make the minimal change that does the task.
- Don't refactor unrelated code unless asked.
- No "nice to have" additions.
- Preserve existing patterns in the codebase.

## When Stuck

- If something still fails after 2-3 attempts, stop and explain the issue. Don't keep trying random fixes.
- Ask for clarification when requirements are unclear.

## Code Review

Review AI-generated and developer-written code after each slice and on demand, especially for:

- **Security:** auth and role checks, tenant isolation (another tenant's data returns 404), input validation, no secrets or activation codes in logs
- **Performance:** N+1 queries, missing indexes, unnecessary re-renders
- **Logic errors:** edge cases, time zones and validity windows, concurrency (quotas, playlist versions)
- **Patterns:** matches the existing codebase and module boundaries

## Communication

- Be concise and direct. Explain the why behind non-obvious decisions, not the obvious.
- When a decision is made in conversation, record it in the docs (project overview, an ADR or `docs/current-feature.md`) so it isn't lost.
- When something in the docs looks outdated or contradictory, point it out instead of silently picking one side.
