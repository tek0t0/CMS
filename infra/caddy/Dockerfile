# "web" image (F-10 decisions 7a and 8): Caddy with its routing rules, the built admin UI and the tv. page.
# Build from the repository root: docker build -f infra/caddy/Dockerfile -t lumavo-web .
# (Dockerfile.dockerignore next to this file limits what is sent to Docker.)
#
# Stage 1 builds the admin UI. Production OIDC settings come from admin-ui/.env.production.
# OIDC_AUTHORITY overrides the Keycloak URL, only for testing the production stack locally.
FROM node:26.15.0-alpine3.25 AS admin-ui
WORKDIR /build
COPY admin-ui/package.json admin-ui/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY admin-ui/ ./
ARG OIDC_AUTHORITY=""
RUN if [ -n "$OIDC_AUTHORITY" ]; then export VITE_OIDC_AUTHORITY="$OIDC_AUTHORITY"; fi \
    && npm run build


FROM caddy:2.11.9-alpine
LABEL org.opencontainers.image.source="https://github.com/tek0t0/lumavo" \
      org.opencontainers.image.description="Lumavo web: Caddy, admin UI and player page"

COPY infra/caddy/Caddyfile /etc/caddy/Caddyfile
COPY infra/caddy/tv/ /srv/tv/
COPY --from=admin-ui /build/dist/ /srv/admin/

# Fails the image build on a broken Caddyfile instead of on the server.
RUN LUMAVO_DOMAIN=example.com caddy validate --config /etc/caddy/Caddyfile --adapter caddyfile
