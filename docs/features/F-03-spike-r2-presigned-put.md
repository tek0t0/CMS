# F-03 Spike: R2 presigned PUT

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M0 Walking skeleton |
| **Type** | Spike, time-boxed to 1 hour |
| **Priority** | Must |
| **Estimate** | 1 h |
| **Depends on** | F-02 (AWS SDK on the final build setup) |
| **Unblocks** | F-12 |
| **Branch** | `chore/f-03-r2-spike` |

## Goal

Prove that direct browser uploads with presigned PUT URLs work against real Cloudflare R2, not just MinIO, before the upload API depends on it (risk R4).

## Decisions that apply

- ADR-004: presigned PUT; S3 API (AWS SDK v2) behind `MediaStorage`. Do not plan on presigned POST policies.
- Presigned URLs use the R2 S3 endpoint; public reads use a separate public base URL.

## What to check

- [ ] Create the R2 bucket in the Cloudflare dashboard: a token scoped to that bucket, a CORS rule (PUT from the admin origin, GET from the player origin) and a public base URL. F-10 reuses this bucket.
- [ ] Presign a PUT bound to the key, Content-Type and Content-Length (a throwaway test or main in pi/, not production code)
- [ ] PUT from the browser through the bucket CORS rule
- [ ] HEAD the object and compare the size
- [ ] Read the object through the public URL
- [ ] Note any difference from MinIO (headers, CORS, path-style vs virtual-hosted)

## Output

A working snippet and the list of R2 quirks, written into Results. F-12 reads this section.

## Results

_Not run yet._
