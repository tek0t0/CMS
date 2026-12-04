# F-13 Media upload UI

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M1 Upload and quotas |
| **Type** | Feature (admin UI) |
| **Priority** | Must |
| **Estimate** | 5 h |
| **Depends on** | F-09, F-12 |
| **Unblocks** | F-16, F-28 |
| **Branch** | `feature/f-13-media-upload-ui` |

## Goal

*As an operator, I want to drop a batch of posters or promotions at once and watch each file upload, so that I can load content in minutes.*

## Requirements

- **REQ-018** Multi-file upload with per-file progress, retry and a small concurrency limit.
- **REQ-026** Preview uses the original file.

## Decisions that apply

- Upload goes straight to storage with XHR (progress events); the API only initiates and finalizes (F-12).
- Thumbnails are deferred; previews use the original file.

## Acceptance criteria

- Given 8 files dropped, then at most 3 upload at a time, each shows its own progress, and a failed file can be retried alone.
- Given an uploaded file, then it appears in the media list with its preview and status badge.
- Given a rejected file (too large, wrong type, taken name), then the error is shown as a readable message on that file only.
- Given the M1 exit check: upload 5 images at once to R2 from the demo site.

## Tasks

- [ ] Upload queue on XHR with concurrency 3, per-file progress and retry
- [ ] Library grid with previews, status badges and a status filter
- [ ] Error messages from Problem Details per file

## Tests

Component tests for the queue (concurrency limit, retry of one file); browser check against SeaweedFS locally and R2 on the demo.

## Learning focus

Concurrency control in the browser, XHR upload progress, rendering lists with status.
