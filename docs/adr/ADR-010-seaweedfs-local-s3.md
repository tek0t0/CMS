# ADR-010: SeaweedFS as the local and CI S3 stand-in (replaces MinIO)

| | |
| --- | --- |
| **Status** | Decided |
| **Date** | 2026-11-27 |
| **Related** | ADR-004 (direct-to-storage upload), F-03 (R2 presigned PUT spike), F-05 (local environment), F-12 (media upload API) |

## Context

ADR-004 chose MinIO as the S3-compatible stand-in for R2 in local development and CI. During F-05 (2026-11-27) no MinIO image could be pulled:

- `minio/minio` no longer exists on Docker Hub, and `quay.io/minio/minio` refuses anonymous pulls, for `latest` and for pinned `RELEASE.*` tags from 2024-12 to 2025-09 alike. A lookup of `postgres:17` worked, so the check itself was sound.
- Public reports agree: MinIO stopped publishing community images in October 2025, deleted the Docker Hub repositories in September 2026, and Quay has required authentication since about 2026-09-24.
- No MinIO image is cached locally, so mirroring a copy into our own registry is not possible either.

Production is not affected: it uses Cloudflare R2 (ADR-004). Only the local and CI stand-in has to change.

## Decision

- Use **SeaweedFS** (`chrislusf/seaweedfs`, Apache-2.0, S3 gateway) as the S3-compatible storage in Docker Compose and in Testcontainers integration tests.
- Pin an exact version tag, never `latest`.
- In Testcontainers it runs as a generic container (there is no dedicated module).
- The app still talks to it only through the S3 API behind `MediaStorage`, with path-style access, so swapping it again stays a configuration change.
- F-05 verifies that SeaweedFS covers what we need before later features rely on it: bucket creation, public (anonymous) GET, a browser upload with a presigned PUT (reusing the F-03 spike page), and AWS SDK v2 compatibility with path-style URLs.

**Verified in F-05 (2026-11-30)** with `chrislusf/seaweedfs:4.55` (`weed mini`):

- Presigned PUT from the browser (F-03 spike page, via the spike's new optional `S3_ENDPOINT`) works, including parallel uploads; CORS allows the signed headers and exposes `ETag`.
- Wrong file (size or type), changed key and expired URL are rejected with 403; `Content-Type` and `Cache-Control` are stored.
- Anonymous GET works, anonymous PUT and LIST are refused, path-style URLs work with the AWS SDK v2 (region `auto` accepted).
- Setup details that matter: the admin keys must be set as environment variables **and** in `s3.json` (with the file alone, `mini` sometimes started fully open); `/readyz` answers before the bucket exists, so the healthcheck probes for `NoSuchKey` instead.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Pinned MinIO tag | No tag can be pulled anonymously from Docker Hub or Quay anymore |
| Build MinIO from source | The community edition is archived; we would maintain an unpatched build ourselves |
| Garage | Light, but needs extra layout commands at setup, and anonymous read works only through its website mode |
| RustFS | Designed as a MinIO drop-in, but younger and less proven |
| LocalStack S3 | Good for tests, but heavy, and parts now need a paid plan |
| Real R2 bucket in CI | Needs secrets in CI, costs operations, and tests would depend on the network |

## Consequences

**Positive**

- Maintained, open-source image that is freely pullable.
- One container for local and CI; production stays on R2.
- The application code does not change: the S3 API is the only contract.

**Negative**

- The integration tests start SeaweedFS as a generic container, which takes a little more setup than the MinIO Testcontainers module.
- SeaweedFS differs from R2 in details (CORS, error messages, presigning edge cases). As with MinIO, CORS mistakes show up only against R2, so the R2 smoke tests stay necessary.
- The docs written before this decision still say MinIO in places (roadmap, specification, F-03/F-04 outcomes, `architecture.html`); they are historical or updated when touched.

**Revisit when**

- The F-05 checks show a gap (for example, presigned PUT or anonymous GET doesn't work as needed).
- SeaweedFS stops publishing images, or changes its licence.
