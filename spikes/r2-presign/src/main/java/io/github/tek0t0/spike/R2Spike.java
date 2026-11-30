package io.github.tek0t0.spike;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

/**
 * F-03 spike: presigned PUT against Cloudflare R2. Throwaway code.
 *
 * <p>Commands:
 *
 * <ul>
 *   <li>{@code presign [--minutes N] <file>...} presigns one PUT per file and writes presigned.json for index.html
 *   <li>{@code head <key>} reads the object metadata and prints the public URL
 * </ul>
 *
 * <p>Configuration comes from environment variables, or from a .env file in the working directory (git-ignored).
 * The secret is never printed.
 *
 * <p>Optional {@code S3_ENDPOINT} (for example {@code http://127.0.0.1:8333} for the local SeaweedFS, ADR-010)
 * replaces the R2 endpoint and switches on path-style URLs; {@code R2_ACCOUNT_ID} is then not needed.
 */
public class R2Spike {

    private static final String CACHE_CONTROL = "public, max-age=31536000, immutable";

    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            usage();
            return;
        }
        Config config = Config.load();
        switch (args[0]) {
            case "presign" -> presign(config, args);
            case "head" -> head(config, args);
            default -> usage();
        }
    }

    private static void presign(Config config, String[] args) throws IOException {
        int minutes = 15;
        List<Path> files = new ArrayList<>();
        for (int i = 1; i < args.length; i++) {
            if (args[i].equals("--minutes")) {
                minutes = Integer.parseInt(args[++i]);
            } else {
                files.add(Path.of(args[i]));
            }
        }
        if (files.isEmpty()) {
            usage();
            return;
        }

        List<String> jsonEntries = new ArrayList<>();
        try (S3Presigner presigner = S3Presigner.builder()
                .endpointOverride(config.endpoint())
                .region(Region.of("auto"))
                .serviceConfiguration(config.s3Configuration())
                .credentialsProvider(config.credentials())
                .build()) {
            for (Path file : files) {
                String fileName = file.getFileName().toString();
                String contentType = contentTypeOf(fileName);
                long size = Files.size(file);
                String key = "spike/" + UUID.randomUUID() + extensionOf(fileName);

                PutObjectRequest put = PutObjectRequest.builder()
                        .bucket(config.bucket())
                        .key(key)
                        .contentType(contentType)
                        .contentLength(size)
                        .cacheControl(CACHE_CONTROL)
                        .build();
                PresignedPutObjectRequest presigned =
                        presigner.presignPutObject(PutObjectPresignRequest.builder()
                                .signatureDuration(Duration.ofMinutes(minutes))
                                .putObjectRequest(put)
                                .build());

                System.out.printf("%n%s (%d bytes, %s)%n  key: %s%n", fileName, size, contentType, key);
                System.out.println("  signed headers: " + presigned.signedHeaders());
                System.out.println("  query parameters: " + queryParameterNames(presigned.url().getQuery()));

                jsonEntries.add(jsonEntry(fileName, size, key, presigned));
            }
        }

        Path out = Path.of("presigned.json");
        Files.writeString(out, "[\n" + String.join(",\n", jsonEntries) + "\n]\n");
        System.out.printf(
                "%nWrote %s (%d entries, valid %d min). Open http://localhost:8000 and upload.%n",
                out, jsonEntries.size(), minutes);
    }

    private static void head(Config config, String[] args) {
        if (args.length < 2) {
            usage();
            return;
        }
        String key = args[1];
        try (S3Client s3 = S3Client.builder()
                .endpointOverride(config.endpoint())
                .region(Region.of("auto"))
                .serviceConfiguration(config.s3Configuration())
                .credentialsProvider(config.credentials())
                .build()) {
            HeadObjectResponse head =
                    s3.headObject(b -> b.bucket(config.bucket()).key(key));
            System.out.println("key:           " + key);
            System.out.println("contentLength: " + head.contentLength());
            System.out.println("contentType:   " + head.contentType());
            System.out.println("cacheControl:  " + head.cacheControl());
            System.out.println("eTag:          " + head.eTag());
            System.out.println("lastModified:  " + head.lastModified());
            System.out.println("public URL:    " + config.publicBaseUrl() + "/" + key);
        }
    }

    /** Only the names, so the signature never lands in a terminal log. */
    private static List<String> queryParameterNames(String query) {
        List<String> names = new ArrayList<>();
        for (String pair : query.split("&")) {
            names.add(pair.split("=", 2)[0]);
        }
        return names;
    }

    /** One presigned.json entry: the headers the browser must send, minus the ones it sets itself. */
    private static String jsonEntry(String fileName, long size, String key, PresignedPutObjectRequest presigned) {
        List<String> headers = new ArrayList<>();
        presigned.signedHeaders().forEach((name, values) -> {
            String lower = name.toLowerCase(Locale.ROOT);
            if (!lower.equals("host") && !lower.equals("content-length")) {
                headers.add("\"" + name + "\": \"" + escape(String.join(",", values)) + "\"");
            }
        });
        return "  {\"fileName\": \"" + escape(fileName) + "\", \"size\": " + size
                + ", \"key\": \"" + escape(key) + "\", \"url\": \"" + escape(presigned.url().toString())
                + "\", \"headers\": {" + String.join(", ", headers) + "}}";
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String contentTypeOf(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".mp4")) {
            return "video/mp4";
        }
        return "application/octet-stream";
    }

    private static String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot).toLowerCase(Locale.ROOT);
    }

    private static void usage() {
        System.out.println("Usage: presign [--minutes N] <file>...  |  head <key>");
    }

    private record Config(
            String endpointOverride,
            String accountId,
            String accessKeyId,
            String secretAccessKey,
            String bucket,
            String publicBaseUrl) {

        static Config load() throws IOException {
            Map<String, String> values = new HashMap<>();
            Path dotEnv = Path.of(".env");
            if (Files.exists(dotEnv)) {
                for (String line : Files.readAllLines(dotEnv)) {
                    String trimmed = line.strip();
                    int eq = trimmed.indexOf('=');
                    if (!trimmed.isEmpty() && !trimmed.startsWith("#") && eq > 0) {
                        values.put(trimmed.substring(0, eq).strip(), trimmed.substring(eq + 1).strip());
                    }
                }
            }
            values.putAll(System.getenv()); // real environment variables win over .env
            String endpointOverride = values.get("S3_ENDPOINT");
            if (endpointOverride != null && endpointOverride.isBlank()) {
                endpointOverride = null;
            }
            return new Config(
                    endpointOverride,
                    endpointOverride == null ? required(values, "R2_ACCOUNT_ID") : values.get("R2_ACCOUNT_ID"),
                    required(values, "R2_ACCESS_KEY_ID"),
                    required(values, "R2_SECRET_ACCESS_KEY"),
                    required(values, "R2_BUCKET"),
                    stripTrailingSlash(required(values, "R2_PUBLIC_BASE_URL")));
        }

        private static String required(Map<String, String> values, String name) {
            String value = values.get(name);
            if (value == null || value.isBlank()) {
                throw new IllegalStateException("Missing configuration: " + name + " (environment variable or .env)");
            }
            return value;
        }

        private static String stripTrailingSlash(String url) {
            return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        }

        /** The override if set; otherwise the EU-jurisdiction R2 endpoint (note the ".eu."). */
        URI endpoint() {
            if (endpointOverride != null) {
                return URI.create(endpointOverride);
            }
            return URI.create("https://" + accountId + ".eu.r2.cloudflarestorage.com");
        }

        /**
         * Path-style ({@code host/bucket/key}) for a custom endpoint, because a local host such as 127.0.0.1 has no
         * {@code bucket.host} names. R2 keeps the SDK default, as tested in F-03.
         */
        S3Configuration s3Configuration() {
            return S3Configuration.builder()
                    .pathStyleAccessEnabled(endpointOverride != null)
                    .build();
        }

        StaticCredentialsProvider credentials() {
            return StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKeyId, secretAccessKey));
        }

        @Override
        public String toString() {
            return "Config[endpoint=" + endpoint() + ", bucket=" + bucket + ", secret=***]";
        }
    }
}
