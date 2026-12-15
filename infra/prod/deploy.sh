#!/usr/bin/env bash
# Deploys one commit of main to the demo server (F-10 decision 9). Installed by setup-server.sh as
# /usr/local/bin/lumavo-deploy and run as the deploy user.
#
# GitHub Actions connects as deploy with the deploy key and sends "deploy <commit hash>". The key's line in
# authorized_keys forces this script (restrict,command=...), so the key can't run anything else; the
# requested command arrives in SSH_ORIGINAL_COMMAND. By hand (rollback without GitHub):
#   sudo -u deploy lumavo-deploy deploy <commit hash>
set -euo pipefail

REPO="tek0t0/lumavo"
APP_DIR="/opt/lumavo"
cd "$APP_DIR"

request="${SSH_ORIGINAL_COMMAND:-$*}"
if [[ ! "$request" =~ ^deploy\ ([0-9a-f]{40})$ ]]; then
  echo "usage: deploy <40-character commit hash>" >&2
  exit 2
fi
sha="${BASH_REMATCH[1]}"

# One deploy at a time (the workflow also queues them).
exec 9>"$APP_DIR/.deploy.lock"
flock -n 9 || { echo "another deploy is running" >&2; exit 1; }

# Only commits in main's history can be deployed (also as rollback targets): a leaked deploy key can't
# deploy a fork's or a branch's code. "ahead" = main is ahead of the commit, i.e. it's an ancestor.
status=$(curl -fsS "https://api.github.com/repos/$REPO/compare/$sha...main" | jq -r .status)
case "$status" in
  identical | ahead) ;;
  *) echo "commit $sha is not on main (compare status: $status)" >&2; exit 1 ;;
esac

echo "== Deploying $sha"
curl -fsS -o compose.yaml.new "https://raw.githubusercontent.com/$REPO/$sha/infra/prod/compose.yaml"
echo "IMAGE_TAG=$sha" > .release.new

# Check the new file and pull its images before touching the running stack.
docker compose -f compose.yaml.new --env-file .env --env-file .release.new config --quiet
docker compose -f compose.yaml.new --env-file .env --env-file .release.new pull --quiet

mv compose.yaml.new compose.yaml
mv .release.new .release
echo "$(date -u +%Y-%m-%dT%H:%M:%SZ) $sha" >> deploys.log

# Recreates only containers whose image or settings changed; waits until every health check is green.
if ! docker compose --env-file .env --env-file .release up -d --remove-orphans --wait --wait-timeout 300; then
  echo "== Deploy failed: containers not healthy" >&2
  docker compose --env-file .env --env-file .release ps -a >&2
  exit 1
fi

# Old images are not kept: a rollback pulls them again from ghcr.io.
docker image prune -af > /dev/null
docker compose --env-file .env --env-file .release ps
echo "== Deployed $sha"
