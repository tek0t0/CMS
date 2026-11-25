# F-03 Spike: R2 presigned PUT

| | |
| --- | --- |
| **Status** | Done |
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

- [x] Create the R2 bucket in the Cloudflare dashboard: a token scoped to that bucket, a CORS rule (PUT from the admin origin, GET from the player origin) and a public base URL. F-10 reuses this bucket.
- [x] Presign a PUT bound to the key, Content-Type and Content-Length (throwaway code in `spikes/r2-presign/`, not production code)
- [x] PUT from the browser through the bucket CORS rule
- [x] Negative tests: a different file size and a different Content-Type are rejected (403); an origin missing from the CORS rule is blocked
- [x] Parallel uploads: presign 2–3 URLs and start the PUTs at the same time from one page (the multi-file upload in F-13 depends on it)
- [x] HEAD the object and compare the size
- [x] Read the object through the public URL
- [x] Note any difference from MinIO (headers, CORS, path-style vs virtual-hosted)

## Output

A working snippet and the list of R2 quirks, written into Results. F-12 reads this section.

## Results

Run on 2026-11-25 against a real R2 bucket (`signage-media`, **EU jurisdiction**) with AWS SDK for Java v2 2.59.9. Code: `spikes/r2-presign/` (`R2Spike.java` presigns and HEADs, `index.html` uploads from the browser, served with `jwebserver`).

**Verdict: GO.** Presigned PUT from the browser works on R2, including 3 parallel uploads (one 8 MB) from one page with progress events. F-12 can build on it with the quirks below.

### Working snippet (redacted)

```java
// Endpoint for an EU-jurisdiction bucket. Region "auto" (R2 ignores it; the SDK requires one).
S3Presigner presigner = S3Presigner.builder()
        .endpointOverride(URI.create("https://" + accountId + ".eu.r2.cloudflarestorage.com"))
        .region(Region.of("auto"))
        .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKeyId, secret)))
        .build();

PutObjectRequest put = PutObjectRequest.builder()
        .bucket(bucket)
        .key(key)                                        // org/{orgId}/media/{uuid} in F-12
        .contentType(contentType)                        // signed: browser must send exactly this
        .contentLength(size)                             // signed: a different size is rejected
        .cacheControl("public, max-age=31536000, immutable") // signed: stored on the object, served on public reads
        .build();

PresignedPutObjectRequest presigned = presigner.presignPutObject(PutObjectPresignRequest.builder()
        .signatureDuration(Duration.ofMinutes(15))
        .putObjectRequest(put)
        .build());
// Return presigned.url() plus the headers the client must send (signedHeaders() minus host and content-length).
```

Browser side: `xhr.open('PUT', url)`, set `Content-Type` and `Cache-Control` to the signed values, `xhr.send(file)`. Progress comes from `xhr.upload.onprogress`.

### Checks

| Check | Result |
| --- | --- |
| Presign | Signed headers: `host`, `content-type`, `content-length`, `cache-control`. Query parameters are only the standard `X-Amz-*` ones; the SDK adds **no checksum parameters**. Virtual-hosted URL (`<bucket>.<account>.eu.r2.cloudflarestorage.com`) works. |
| Happy-path PUT (curl and browser) | 200 with a quoted `ETag` |
| Parallel browser upload | 3 PUTs at once (179 KB, 179 KB, 8.3 MB) from `http://localhost:8000`: all 200, interleaved progress, one `OPTIONS` preflight per PUT |
| Wrong Content-Type / wrong size / signed header missing | 403 `SignatureDoesNotMatch` for all three |
| HEAD | Size, Content-Type and Cache-Control match what was signed |
| Public URL (`pub-<id>.r2.dev`) | 200, bytes identical to the original, `Cache-Control: public, max-age=31536000, immutable`, `ETag`; with an allowed `Origin` it returns `Access-Control-Allow-Origin` and exposes `ETag` |
| Blocked origins | Preflight 403 for `http://localhost:8001` and for `http://127.0.0.1:8000`; the browser never sends the PUT |
| Expired URL | Not run (optional) |

### R2 quirks (input for F-05, F-10, F-12)

1. **Jurisdiction is part of the endpoint.** An EU-jurisdiction bucket is reached only through `https://<account>.eu.r2.cloudflarestorage.com`. A *location hint* (for example EEUR) is not a jurisdiction: such a bucket uses the default endpoint and has no residency guarantee. The first bucket was created with the hint by mistake and recreated.
2. **A jurisdiction or endpoint mismatch returns `403 AccessDenied`**, not `NoSuchBucket` or `SignatureDoesNotMatch`, which looks like a permission problem. API tokens are scoped to a bucket in one jurisdiction. If F-12 sees `AccessDenied` on every call, check the endpoint first.
3. **Every signed header must be allowed by the CORS rule.** Signing `Cache-Control` makes the browser preflight ask for `cache-control`; with only `content-type` in `AllowedHeaders` the preflight is 403 and the upload fails in the browser (curl does not notice). The rule needs `"AllowedHeaders": ["content-type", "cache-control"]`.
4. **`ExposeHeaders: ["ETag"]` is needed** for browser JavaScript to read the ETag (upload response and public GET).
5. **CORS origins match exactly.** `http://localhost:8000` and `http://127.0.0.1:8000` are different origins. F-10 must list the exact admin and player origins.
6. **All signature failures look the same** (`SignatureDoesNotMatch`): R2 does not say whether the size, the type or a header was wrong. Finalize (F-12) checks size and type itself with HEAD and magic bytes.
7. **R2 error bodies are verbose:** `SignatureDoesNotMatch` returns the full canonical request, including the host with the account ID and the access key ID. F-12 must never pass R2 error bodies to the client or log them raw; map them to our Problem Details codes.
8. **Cache-Control set at upload is stored and served** on the public URL, so long immutable caching needs no extra Cloudflare rule.
9. **r2.dev is for development only** (rate-limited). F-10 needs a custom domain for public reads, plus the real origins in the CORS rule.
10. CORS preflight results are cached by the browser for `MaxAgeSeconds` (3600): after changing the rule, a page that already did a preflight may need a reload in a new tab.

### MinIO differences (from documentation, not run; verify in F-05)

- MinIO needs **path-style** URLs (`forcePathStyle(true)` on the SDK builders); R2 worked with the SDK default (virtual-hosted). `MediaStorage` configuration therefore needs a path-style flag next to the endpoint.
- MinIO accepts any region (for example `us-east-1`); R2 uses `auto`. Region comes from configuration.
- MinIO handles CORS through a server-wide setting that allows all origins by default, not a per-bucket rule. **Local tests will not catch CORS mistakes** such as quirk 3; only R2 does.
- Public reads on MinIO come from an anonymous bucket policy and the URL is `<endpoint>/<bucket>/<key>`; on R2 they come from r2.dev or a custom domain. The public base URL is separate configuration either way (as already decided).

### Inputs for F-12

- `MediaStorage` configuration: S3 endpoint (with `.eu.`), region, path-style flag, bucket, credentials, public base URL.
- Initiate returns the presigned URL **and** the headers the client must send (`Content-Type`, `Cache-Control`), so the admin UI never hard-codes them.
- Finalize: HEAD and compare `contentLength` and `contentType` with the reservation; then check magic bytes.
- Map R2 errors to our own codes; never forward or log R2 error bodies.

## Outcome

GO for presigned PUT on R2 (risk R4 closed). The developer set up the bucket in the dashboard and ran the browser tests; the assistant wrote the spike code on request and ran the presign, curl and HEAD checks. The detailed results are above.

Decisions and inputs for later features:

- **Bucket:** `signage-media`, EU jurisdiction (endpoint with `.eu.`), r2.dev public access for development, API token with Object Read & Write scoped to this bucket only. The bucket is empty after the spike (spike objects deleted). F-10 reuses it.
- **CORS rule (development):** origins `http://localhost:8000`; methods `PUT`, `GET`, `HEAD`; allowed headers `content-type`, `cache-control`; exposed header `ETag`; max age 3600. F-10 replaces the origins with the real admin and player origins.
- **Cache-Control is signed into the upload** (`public, max-age=31536000, immutable`), so it is stored on the object; this requires `cache-control` in the CORS allowed headers.
- **Credentials** live only in `spikes/r2-presign/.env` (git-ignored). Presigned URLs are written to `presigned.json` (git-ignored, temporary credentials).
- Docker is not installed on the dev machine; F-05 needs it.
