# Features

One file per feature, spike and chore. **The ID is the execution order**: work through them from F-01 to F-34. Every dependency has a lower number, so the next number is always ready once the ones before it are Done.

Each file is the only place its details live: requirements, business rules, decisions, acceptance criteria, tasks and tests. `docs/Roadmap/Roadmap.md` keeps only the plan around them (milestones, risks, decisions log, traceability). During feature work, only the feature file is loaded, together with `project-overview.md`, `coding-standards.md`, `ai-interaction.md` and `current-feature.md`. The workflow is in `docs/ai-interaction.md`.

**Status values:** Not started · In progress · Done. Update the status here and in the feature file.

**Changing the order:** only with the developer's OK, and only if no feature in between depends on the one being moved. Features that nothing later depends on before release (F-27 to F-30, F-32) can move later without blocking others.

## Execution order

| ID | Feature | Type | Milestone | Estimate | Depends on | Status |
| --- | --- | --- | --- | --- | --- | --- |
| [F-01](F-01-spike-real-tv-check.md) | Spike: Real TV check (home TV) | Spike | M0 | 1 h | none | In progress |
| [F-02](F-02-build-tooling-and-platform-upgrade.md) | Build tooling and platform upgrade | Chore | M0 | 2 h | none | Not started |
| [F-03](F-03-spike-r2-presigned-put.md) | Spike: R2 presigned PUT | Spike | M0 | 1 h | F-02 | Not started |
| [F-04](F-04-adr-baseline.md) | ADR baseline | Docs | M0 | 2 h | none | Not started |
| [F-05](F-05-local-environment-and-schema.md) | Local environment and schema baseline | Feature | M0 | 4 h | F-02 | Not started |
| [F-06](F-06-ci-pipeline.md) | CI pipeline | Feature | M0 | 4 h | F-02, F-05 | Not started |
| [F-07](F-07-api-foundation.md) | API foundation | Feature | M0 | 6 h | F-05, F-06 | Not started |
| [F-08](F-08-auth-tenancy-provisioning.md) | Authentication, tenancy and organization provisioning | Feature | M0 | 7 h | F-05, F-07 | Not started |
| [F-09](F-09-admin-ui-shell.md) | Admin UI shell | Feature | M0 | 6 h | F-08 | Not started |
| [F-10](F-10-demo-deployment.md) | Demo deployment | Feature | M0 | 5 h | F-06, F-09 | Not started |
| [F-11](F-11-plans-entitlements-quotas.md) | Plans, entitlements and quotas | Feature | M1 | 8 h | F-08, F-09 | Not started |
| [F-12](F-12-media-upload-api.md) | Media upload API | Feature | M1 | 9 h | F-03, F-11 | Not started |
| [F-13](F-13-media-upload-ui.md) | Media upload UI | Feature | M1 | 5 h | F-09, F-12 | Not started |
| [F-14](F-14-playlist-management.md) | Playlist management | Feature | M2 | 4 h | F-08, F-09 | Not started |
| [F-15](F-15-playlist-items-api.md) | Playlist items API | Feature | M2 | 7 h | F-12, F-14 | Not started |
| [F-16](F-16-playlist-items-editor-ui.md) | Playlist items editor UI | Feature | M2 | 6 h | F-13, F-15 | Not started |
| [F-17](F-17-validity-windows.md) | Validity windows | Feature | M2 | 6 h | F-15, F-16 | Not started |
| [F-18](F-18-screens-and-activation-codes.md) | Screens and activation codes | Feature | M3 | 8 h | F-11, F-14 | Not started |
| [F-19](F-19-bulk-playlist-assignment.md) | Bulk playlist assignment | Feature | M3 | 4 h | F-15, F-18 | Not started |
| [F-20](F-20-pairing-and-device-token.md) | Pairing and device token | Feature | M3 | 6 h | F-18 | Not started |
| [F-21](F-21-player-playlist-endpoint.md) | Player playlist endpoint | Feature | M3 | 4 h | F-17, F-19, F-20 | Not started |
| [F-22](F-22-player-app-pairing-and-polling.md) | Player app: pairing and polling | Feature | M3 | 4 h | F-01, F-21 | Not started |
| [F-23](F-23-playback-evaluation.md) | Playback evaluation | Feature | M3 | 4 h | F-22 | Not started |
| [F-24](F-24-playback-renderer.md) | Playback renderer | Feature | M3 | 7 h | F-23 | Not started |
| [F-25](F-25-offline-caching.md) | Offline caching | Feature | M4 | 6 h | F-24 | Not started |
| [F-26](F-26-prefetch-eviction-nightly-reload.md) | Prefetch, eviction and nightly reload | Feature | M4 | 4 h | F-25 | Not started |
| [F-27](F-27-upload-cleanup-job.md) | Upload cleanup job | Feature | M4 | 4 h | F-12 | Not started |
| [F-28](F-28-media-rename-archive-restore.md) | Media rename, archive and restore | Feature | M4 | 5 h | F-13, F-15, F-21 | Not started |
| [F-29](F-29-media-delete.md) | Media delete | Feature | M4 | 5 h | F-27, F-28 | Not started |
| [F-30](F-30-replace-file.md) | Replace file | Feature | M4 | 5 h | F-28, F-29 | Not started |
| [F-31](F-31-security-hardening.md) | Security hardening | Feature | M4 | 6 h | F-10, F-20 | Not started |
| [F-32](F-32-observability-and-operations.md) | Observability and operations | Feature | M5 | 6 h | F-10 | Not started |
| [F-33](F-33-documentation-and-portfolio.md) | Documentation and portfolio | Docs | M5 | 6 h | F-01 to F-32 | Not started |
| [F-34](F-34-end-to-end-tests-and-release.md) | End-to-end tests and release | Feature | M5 | 8 h | F-01 to F-33 | Not started |

Total: about 175 hours.

## Feature file template

Sections: header table (Status, Milestone, Type, Priority, Estimate, Depends on, Unblocks, Branch), Goal, Requirements, Business rules, Decisions that apply, Acceptance criteria, Tasks, Tests, Learning focus, Open points. Spikes have "What to check" and Results instead of tasks and tests. Project-wide decisions are referenced from the overview, not copied. When a feature is done, add an **Outcome** section (what was built, decisions made during the work).

Observations, measurements and test results go into the feature file itself (Results for spikes, Outcome for features), not into separate files. Spike code (test pages, experiments) lives in `spikes/<name>/`.
