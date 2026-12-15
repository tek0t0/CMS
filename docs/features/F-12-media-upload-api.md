# F-12 Media upload API

| | |
| --- | --- |
| **Status** | Not started |
| **Milestone** | M1 Upload and quotas |
| **Type** | Feature (backend) |
| **Priority** | Must |
| **Estimate** | 9 h |
| **Depends on** | F-03, F-11 |
| **Unblocks** | F-13, F-15, F-27 |
| **Branch** | `feature/f-12-media-upload-api` |

## Goal

*As the platform, I want every file checked before it is used, so that only real images reach the screens.*

## Requirements

- **REQ-008** Storage keys prefixed `org/{orgId}/`.
- **REQ-016** Upload JPEG and PNG, validated by file signature.
- **REQ-017** Direct-to-storage upload: initiate, presigned PUT, finalize.
- **REQ-019** Idempotent finalize; size, magic bytes and dimensions checked.
- **REQ-020** Public URL returned only when media is READY.

## Business rules

- **BR-1** Tenant scoping (cross-tenant finalize returns 404). **BR-8** Unique names, case-insensitive. **BR-9** Atomic quota counters.

## Decisions that apply

- Upload flow and rules: overview, Key Flows (Upload Flow).
- ADR-004: `MediaStorage` interface, S3 implementation; SeaweedFS locally and in CI (path-style access; ADR-010 replaced MinIO).
- ADR-005: quota reserved with the conditional `UPDATE` from F-11.
- Storage key `org/{orgId}/media/{uuid}`; content is immutable per key.
- Use the R2 findings in F-03 (Results).
- Production storage set up in F-10 (decision 13): bucket `lumavo-media` (EU jurisdiction), public base URL `https://media.lumavo.app`, CORS for `admin.` and `tv.`. This feature creates the **bucket-scoped API token** (Object Read & Write on `lumavo-media` only), adds it to the server's `.env` (see `infra/prod/.env.example`) and the password manager, and tests the API against it.

## Acceptance criteria

- Given a JPEG within limits, when upload starts, then a PENDING row is created, quota is reserved and a presigned PUT URL valid for about 15 minutes is returned, bound to the key, Content-Type and Content-Length.
- Given a file above the plan's max image size, then the response is 413. Given an unsupported type, it is 400 `INVALID_FILE`. Given a taken name, it is 409 `NAME_ALREADY_EXISTS`.
- Given a stored object whose size matches and whose magic bytes are JPEG or PNG, when finalize is called, then the media becomes READY with width and height, and only then gets a public URL.
- Given a renamed non-image file, when finalize is called, then the object is deleted, the media becomes FAILED and the quota is released.
- Given finalize is called twice, then the second call returns the same result and quota is counted once. Given it is called after `uploadExpiresAt`, the response is `UPLOAD_EXPIRED`.
- Given dimensions above the configured maximum (proposed 10,000 px per side), then the upload is rejected.
- Given `GET /v1/admin/media`, then it is paged and filterable by status.

## Tasks

- [ ] `MediaStorage` interface and S3 implementation: presign PUT, HEAD, ranged read, delete, public URL
- [ ] Contracts for initiate, complete, list, get
- [ ] Initiate: role, type, size and name checks, quota reservation, PENDING row
- [ ] Finalize: HEAD, header bytes, magic-byte check, dimension decode, idempotency
- [ ] `GET /v1/admin/media` (paging, status filter) and `GET /v1/admin/media/{id}`

## Tests

SeaweedFS integration tests: happy path, wrong magic bytes, size mismatch, double finalize, parallel quota, cross-tenant finalize returns 404, expired upload.

Carried over from F-08 (first tenant resource): with `TenantFixture.createTwoOrganizations()`, a user of organization A reading media of organization B gets 404 with a body identical to a missing id (BR-1, F-08 acceptance criterion 3). The media repository must pass the ArchUnit tenant rule (`ArchitectureTests`).

## Learning focus

AWS SDK v2 and presigned URLs, validating files by content, idempotent endpoints.
