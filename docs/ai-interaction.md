# AI Interaction Guidelines

How Claude Code (or any AI assistant) should work in this repository.

## Workflow

- Read `current-feature.md` first and stay inside that slice. Ask before expanding scope.
- For anything non-trivial, propose a short plan and discuss trade-offs before writing code. Avoid overengineering.
- **Learning Mode** (see root `CLAUDE.md`): the developer writes the code. The assistant explains the approach, gives pseudo code, waits for the implementation, then reviews it.
- Work in small steps: one change, run the tests, review, then continue.
- When a decision is made in conversation, record it in the docs (overview, ADR or `current-feature.md`) so it isn't lost.

## Rules

- Follow `coding-standards.md` and the app's own `CLAUDE.md`.
- Never touch the database schema by hand; always add a Flyway migration.
- Never take the tenant from request input.
- Never commit secrets, and never commit or push without being asked.
- Do not add dependencies or new tools without saying why.
- If tests fail, report the failure honestly with the output; do not weaken or skip tests to make them pass.

## Communication

- Be concise. Explain the why for decisions, not the obvious.
- When something in the docs looks outdated or contradictory, point it out instead of silently picking one side.
