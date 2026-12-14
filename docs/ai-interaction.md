# AI Interaction Guidelines

How Claude Code (or any AI assistant) works in this repository.

## Working Mode

There are two modes:

- **`learning`** (default, see root `CLAUDE.md`): the developer writes the code. The assistant explains the approach, gives pseudo code, waits for the implementation, then reviews it.
- **`implement`**: the assistant writes the code itself, following the same workflow, rules and standards.

How the mode is chosen, highest priority first:

1. **Prompt prefix** for a single task: `[implement] ...` or `[learn] ...` at the start of the message. It applies to that task only.
2. **Feature mode**: the `Mode:` line under "Now" in `docs/current-feature.md`.
3. **Default**: `learning`.

The assistant states the active mode at the start of each task. When it is unclear, it asks.

In both modes the assistant may edit docs, ADRs and `docs/current-feature.md` directly. Running builds and tests, reading code and explaining errors are always fine.

## Context Loading

Feature specs live in `docs/features/` (one file per feature, index in `docs/features/README.md`). During feature work, load only:

- the active feature file (linked from `docs/current-feature.md`),
- `docs/project-overview.md`, `docs/coding-standards.md`, `docs/ai-interaction.md`, `docs/current-feature.md` (loaded through `CLAUDE.md`),
- the app's own `CLAUDE.md` and the code involved.

Do not read `docs/Roadmap/`, `docs/project-specifications.md` or other feature files unless the developer asks, or the feature file is missing something. In that case, say what is missing and fix the feature file, so the next session doesn't need the roadmap either.

## Workflow

Every feature follows these steps:

1. **Select** - Pick the next feature from `docs/features/README.md`. Check that its dependencies are Done; if not, say so and ask before starting.
2. **Document** - Fill the "Now" section of `docs/current-feature.md` with the template below, copying the goal, acceptance criteria and tasks from the feature file. Set the feature's status to In progress (feature file and index). Stay inside that feature.
3. **Plan** - For anything non-trivial, propose a short plan and discuss trade-offs before any code. Settle the feature file's open points. Avoid overengineering.
4. **Branch** - Create the branch named in the feature file (`feature/<name>`; `fix/<name>` and `chore/<name>` for work outside a feature).
5. **Contract** - If the API changes, update `contracts/openapi.yaml` first, then the backend and the frontends (ideally in the same commit).
6. **Implement** - In small steps: one change, run the tests, review, continue. Tick tasks in `docs/current-feature.md` as they are done. In `learning` mode the assistant gives the approach and pseudo code and the developer implements; in `implement` mode the assistant writes the code.
7. **Test** - Each feature ships with its tests (every business rule has at least one). Build and tests must pass: `.\mvnw.cmd test` in `api/` (see `api/CLAUDE.md`), `npm run build` for the UIs once they exist. UI work also gets a check in the browser.
8. **Iterate** - Adjust until it works and the review is clean.
9. **Commit** - Only after build and tests pass, and only when asked.
10. **Merge** - Ask before merging to `main`. `main` is protected (ruleset "main protection", since F-06): direct pushes are rejected, so push the branch, open a pull request, and merge it on GitHub with a merge commit (`gh pr merge --merge`) once the required checks `API (verify)`, `Contract (lint)`, `Admin UI (check, test, build)` and `Dependencies (submit + review)` are green. Then update the local `main` with `git pull`.
11. **Delete branch** - Ask before deleting the branch after the merge (remote and local).
12. **Close** - Check the Definition of Done in `coding-standards.md`, then:
    - In the feature file: tick the tasks, set Status to Done, and add an **Outcome** section (what was built, decisions made during the work).
    - In `docs/features/README.md`: set the status to Done.
    - Decisions that change project-wide behavior also go into `project-overview.md` or an ADR.
    - In `docs/current-feature.md`: add one line to History (`- **F-xx Title** (done, <date>): <one-sentence summary>. [spec](features/F-xx-....md)`), reset "Now" to `_No feature in progress. Pick the next one from docs/features/README.md._`, and update "Next".

### "Now" template for `docs/current-feature.md`

```markdown
## Now

**F-xx Title** · [spec](features/F-xx-....md)

Mode: learning
Branch: `feature/...`
Started: <date>

### Goal

<user story from the feature file>

### Acceptance criteria

- <copied from the feature file>

### Tasks

- [ ] <copied from the feature file>

### Decisions and notes

- <decisions made while working; moved to the feature file's Outcome when closing>
```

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
- Never put "Generated with Claude", `Co-Authored-By: Claude` or similar attribution in commit messages, pull request titles or descriptions, PR or issue comments, or anywhere else.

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
- When a decision is made in conversation, record it in the docs (`docs/current-feature.md` while the feature runs, then the feature file's Outcome; project overview or an ADR when it is project-wide) so it isn't lost.
- When something in the docs looks outdated or contradictory, point it out instead of silently picking one side.
