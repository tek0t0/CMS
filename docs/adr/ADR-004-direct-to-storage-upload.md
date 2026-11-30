# ADR-004: Direct-to-storage upload with presigned PUT, S3 API behind `MediaStorage`

| | |
| --- | --- |
| **Status** | Decided |
| **Date** | 2026-11-26 |
| **Related** | F-03 (R2 presigned PUT spike), F-12 (media upload API), ADR-005 (quotas) |

## Context

Users upload images now and videos later (up to 50 MB on Free, more on paid plans), often several at once. Streaming those bytes through the Java API would tie up memory, bandwidth and request time on the one VPS.

Players on TVs download every media file, often repeatedly, so egress cost grows with every screen. Cloudflare R2 has no egress fees. Locally and in CI we need a stand-in that runs in Docker and Testcontainers.

The F-03 spike confirmed that browser uploads with presigned PUT work on an EU-jurisdiction R2 bucket, including parallel uploads, and recorded the quirks (jurisdiction in the endpoint, signed headers must be allowed by CORS, `Cache-Control` signed into the upload).

## Decision

- Three-step upload: **initiate** (API checks role, type, size, name and quota, inserts `PENDING` media, returns a presigned PUT URL valid about 15 minutes), **upload** (browser PUTs straight to storage), **finalize** (API checks the object with HEAD and magic bytes, then marks it `READY` or `FAILED`). Finalize is idempotent.
- Storage is accessed through a `MediaStorage` interface with one S3 implementation on the AWS SDK for Java v2.
- Production uses Cloudflare R2; local development and CI use MinIO (path-style access). **Amended 2026-11-27 by [ADR-010](ADR-010-seaweedfs-local-s3.md):** MinIO images are no longer pullable; SeaweedFS replaces it locally and in CI.
- The S3 endpoint and the public base URL are separate configuration values.
- Every upload gets a new, unguessable key (`org/{orgId}/media/{uuid}`); content per key is immutable, so long `Cache-Control` headers are safe. Replacing a file writes a new key.
- Public URLs are returned only for `READY` media. A scheduled cleanup job marks expired `PENDING` uploads `ABANDONED`, releases quota and retries failed deletes.
- Presigned POST policies are not used.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Upload through the API (multipart) | Simple, but every byte goes through the small server; slow and memory-heavy for video |
| Presigned POST with a policy | Can enforce size in the policy, but R2 support is not reliable; F-03 tested PUT only |
| AWS S3 in production | Egress is charged per GB, which grows with every screen |
| MinIO or local disk in production | Disk, backups and bandwidth all land on one server |
| Provider-specific SDK | Ties the code to one vendor; the S3 API covers R2, MinIO and AWS |

## Consequences

**Positive**

- The API handles only small JSON requests; large files never touch it.
- Free egress keeps player downloads cheap; immutable keys make caching (browser, service worker, later CDN) trivial.
- One implementation runs against R2, MinIO and AWS.

**Negative**

- A presigned PUT cannot strictly enforce the size; finalize must compare the real size with the declared one and reject mismatches.
- Uploads are a three-step flow with a `PENDING` state, so there are partial failures to handle (abandoned uploads, failed deletes) and a cleanup job to run.
- Media are public (unguessable URLs, no auth). Fine for signage content; private delivery is a later escalation if abuse appears.
- Bucket CORS must list the admin UI origin and the signed headers; MinIO ignores bucket CORS, so CORS mistakes show up only against R2.

**Revisit when**

- Abuse turns public media into a file host (move to private delivery or signed GETs).
- R2 changes its free tier or presigning behavior.
