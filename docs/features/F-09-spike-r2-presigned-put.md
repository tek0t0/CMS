# F-09 Spike: R2 presigned PUT

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M0 Walking skeleton |
| **Type** | Spike, time-boxed to 1 hour |
| **Priority** | Must |
| **Estimate** | 1 h |
| **Depends on** | F-08 (R2 bucket and CORS rule) |
| **Unblocks** | F-12 |
| **Branch** | `chore/f-09-r2-spike` |

## Goal

Prove that direct browser uploads with presigned PUT URLs work against real Cloudflare R2, not just MinIO, before the upload API depends on it (risk R4).

## Decisions that apply

- ADR-004: presigned PUT; S3 API (AWS SDK v2) behind `MediaStorage`. Do not plan on presigned POST policies.
- Presigned URLs use the R2 S3 endpoint; public reads use a separate public base URL.

## What to check

- [ ] Presign a PUT bound to the key, Content-Type and Content-Length
- [ ] PUT from the browser through the bucket CORS rule
- [ ] HEAD the object and compare the size
- [ ] Read the object through the public URL
- [ ] Note any difference from MinIO (headers, CORS, path-style vs virtual-hosted)

## Output

A working snippet and the list of R2 quirks, written into Results. F-12 reads this section.

## Results

_Not run yet._
