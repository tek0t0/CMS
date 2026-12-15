# Production Keycloak image (F-10 decision 6a). Build from this folder: docker build -t lumavo-keycloak infra/keycloak
# Locally, docker-compose.yaml still runs the plain image with start-dev; this image is for the server.
#
# Stage 1: "kc.sh build" fixes the build-time options (database vendor, health endpoint) once,
# so the server starts with --optimized and skips that work on every start.
FROM quay.io/keycloak/keycloak:26.6.4 AS builder
ENV KC_DB=postgres \
    KC_HEALTH_ENABLED=true
RUN /opt/keycloak/bin/kc.sh build


FROM quay.io/keycloak/keycloak:26.6.4
LABEL org.opencontainers.image.source="https://github.com/tek0t0/lumavo" \
      org.opencontainers.image.description="Lumavo Keycloak (optimized build with the signage realm)"

COPY --from=builder /opt/keycloak/ /opt/keycloak/
# Imported on the first start only: an existing realm is skipped. The ${...} placeholders in the file
# are filled from environment variables (redirect URIs, registration, email verification).
COPY signage-realm.json /opt/keycloak/data/import/

ENTRYPOINT ["/opt/keycloak/bin/kc.sh"]
CMD ["start", "--optimized", "--import-realm"]
