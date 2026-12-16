#!/usr/bin/env bash
# Sets up the demo server (F-10 decision 11). Idempotent: safe to rerun, and rerunning it on a fresh
# Ubuntu server rebuilds it. Run as the admin user (ubuntu) from the copied infra/prod folder:
#
#   sudo bash setup-server.sh <deploy public key file> [domain]
#
# The deploy key is the key GitHub Actions uses (its private half is a secret of the GitHub Environment
# "demo"). Steps: see docs/runbooks/server-operations.md.
set -euo pipefail

DEPLOY_PUBKEY_FILE="${1:?usage: sudo bash setup-server.sh <deploy public key file> [domain]}"
DOMAIN="${2:-lumavo.app}"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_DIR=/opt/lumavo
ADMIN_USER="${SUDO_USER:-}"

step() { printf '\n== %s\n' "$*"; }

# Writes stdin to a file only if the content differs; returns 0 if it changed (so a service is reloaded
# only when its config really changed).
write_if_changed() {
  local target="$1" tmp
  tmp="$(mktemp)"
  cat > "$tmp"
  if [[ -f "$target" ]] && cmp -s "$tmp" "$target"; then rm -f "$tmp"; return 1; fi
  install -m 0644 "$tmp" "$target"
  rm -f "$tmp"
  return 0
}

# --- Safety checks before anything changes ---
[[ $EUID -eq 0 ]] || { echo "Run with sudo." >&2; exit 1; }
[[ -n "$ADMIN_USER" && "$ADMIN_USER" != root ]] || { echo "Run with sudo from the admin user (ubuntu), not as root." >&2; exit 1; }
# Password login is switched off below: the admin user must already log in with a key.
[[ -s "/home/$ADMIN_USER/.ssh/authorized_keys" ]] || { echo "$ADMIN_USER has no SSH key in authorized_keys; aborting." >&2; exit 1; }
grep -qE '^ssh-ed25519 [A-Za-z0-9+/=]+( .*)?$' "$DEPLOY_PUBKEY_FILE" || { echo "$DEPLOY_PUBKEY_FILE is not one ed25519 public key." >&2; exit 1; }
[[ -f "$SCRIPT_DIR/deploy.sh" ]] || { echo "deploy.sh not found next to this script." >&2; exit 1; }

step "Clock: UTC with automatic time sync (11h)"
timedatectl set-timezone UTC
timedatectl set-ntp true

step "Packages and pending updates"
export DEBIAN_FRONTEND=noninteractive
apt-get update -q
apt-get upgrade -yq
apt-get install -yq ca-certificates curl jq openssl ufw fail2ban unattended-upgrades

step "Docker from Docker's apt repository (11f)"
install -m 0755 -d /etc/apt/keyrings
if [[ ! -s /etc/apt/keyrings/docker.asc ]]; then
  curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
  chmod a+r /etc/apt/keyrings/docker.asc
fi
# shellcheck source=/dev/null
. /etc/os-release
write_if_changed /etc/apt/sources.list.d/docker.sources <<EOF || true
Types: deb
URIs: https://download.docker.com/linux/ubuntu
Suites: ${UBUNTU_CODENAME:-$VERSION_CODENAME}
Components: stable
Signed-By: /etc/apt/keyrings/docker.asc
EOF
apt-get update -q
apt-get install -yq docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin

step "Container logs to journald, kept 30 days / at most 2 GB (decision 14)"
install -d /etc/docker
# tag = container name, so: journalctl -t lumavo-api-1
if write_if_changed /etc/docker/daemon.json <<'EOF'
{
  "log-driver": "journald",
  "log-opts": { "tag": "{{.Name}}" }
}
EOF
then systemctl restart docker; fi
systemctl enable --now docker
install -d /etc/systemd/journald.conf.d
if write_if_changed /etc/systemd/journald.conf.d/lumavo.conf <<'EOF'
[Journal]
Storage=persistent
SystemMaxUse=2G
MaxRetentionSec=30day
EOF
then systemctl restart systemd-journald; fi

step "Swap file 2 GB, a safety net against out-of-memory kills (11g)"
if ! grep -qx /swapfile <<< "$(swapon --show=NAME --noheadings)"; then
  if [[ ! -f /swapfile ]]; then
    fallocate -l 2G /swapfile
    chmod 600 /swapfile
    mkswap /swapfile
  fi
  swapon /swapfile
fi
grep -q '^/swapfile ' /etc/fstab || echo '/swapfile none swap sw 0 0' >> /etc/fstab

step "Deploy user, app folder and the deploy key with a forced command (11b, decision 9)"
id deploy &> /dev/null || useradd --create-home --shell /bin/bash deploy
usermod -aG docker deploy
install -d -o deploy -g deploy -m 0750 "$APP_DIR"
install -o root -g root -m 0755 "$SCRIPT_DIR/deploy.sh" /usr/local/bin/lumavo-deploy
# Shortcut for docker compose with the right files, from any folder and any user: lumavo ps, lumavo logs -f api
write_if_changed /usr/local/bin/lumavo <<'EOF' || true
#!/bin/sh
# docker compose for the Lumavo stack in /opt/lumavo, e.g.: lumavo ps | lumavo logs -f api | lumavo restart api
cd /opt/lumavo || exit 1
[ "$(id -un)" = deploy ] || exec sudo -u deploy /usr/local/bin/lumavo "$@"
exec docker compose --env-file .env --env-file .release "$@"
EOF
chmod 0755 /usr/local/bin/lumavo
install -d -o deploy -g deploy -m 0700 /home/deploy/.ssh
# restrict = no shell, no port forwarding, no agent; command = the only thing this key can run.
printf 'restrict,command="/usr/local/bin/lumavo-deploy" %s\n' "$(head -n 1 "$DEPLOY_PUBKEY_FILE")" \
  | write_if_changed /home/deploy/.ssh/authorized_keys || true
chown deploy:deploy /home/deploy/.ssh/authorized_keys
chmod 0600 /home/deploy/.ssh/authorized_keys

step "Secrets: generated on the server if missing (decision 10)"
secret() { openssl rand -hex 32; }
if [[ ! -f "$APP_DIR/.env" ]]; then
  install -o deploy -g deploy -m 0600 /dev/null "$APP_DIR/.env"
  cat > "$APP_DIR/.env" <<EOF
# Production settings and secrets (see infra/prod/.env.example). Copy every value into the password manager.
LUMAVO_DOMAIN=$DOMAIN
POSTGRES_PASSWORD=$(secret)
CMS_DB_PASSWORD=$(secret)
KEYCLOAK_DB_PASSWORD=$(secret)
EOF
  # Keycloak's temporary admin for the first start; deleted after a permanent admin exists (runbook).
  install -o deploy -g deploy -m 0600 /dev/null "$APP_DIR/keycloak-bootstrap.env"
  cat > "$APP_DIR/keycloak-bootstrap.env" <<EOF
KC_BOOTSTRAP_ADMIN_USERNAME=bootstrap-admin
KC_BOOTSTRAP_ADMIN_PASSWORD=$(secret)
EOF
  echo "Created $APP_DIR/.env and keycloak-bootstrap.env (mode 600, owner deploy)."
else
  echo "$APP_DIR/.env exists; left unchanged."
fi
chown deploy:deploy "$APP_DIR/.env"
chmod 0600 "$APP_DIR/.env"

step "Automatic security updates, no automatic reboot (11e)"
write_if_changed /etc/apt/apt.conf.d/20auto-upgrades <<'EOF' || true
APT::Periodic::Update-Package-Lists "1";
APT::Periodic::Unattended-Upgrade "1";
EOF
write_if_changed /etc/apt/apt.conf.d/52lumavo-unattended-upgrades <<'EOF' || true
// Reboots happen only in the weekly window below (lumavo-reboot-if-required.timer).
Unattended-Upgrade::Automatic-Reboot "false";
EOF
systemctl enable --now unattended-upgrades

step "Weekly reboot window: Monday 04:00 Bulgarian time, only if an update needs it (11e)"
write_if_changed /etc/systemd/system/lumavo-reboot-if-required.service <<'EOF' || true
[Unit]
Description=Reboot if an installed update requires it (Lumavo, F-10 decision 11e)

[Service]
Type=oneshot
ExecStart=/bin/sh -c 'if [ -f /var/run/reboot-required ]; then /usr/bin/systemctl reboot; fi'
EOF
write_if_changed /etc/systemd/system/lumavo-reboot-if-required.timer <<'EOF' || true
[Unit]
Description=Weekly reboot window for updates (Lumavo)

[Timer]
# Time zone in the schedule: follows summer and winter time while the server clock stays UTC.
OnCalendar=Mon *-*-* 04:00:00 Europe/Sofia

[Install]
WantedBy=timers.target
EOF
systemctl daemon-reload
systemctl enable --now lumavo-reboot-if-required.timer

step "Firewall: only SSH, HTTP, HTTPS (11c)"
ufw default deny incoming
ufw default allow outgoing
ufw allow 22/tcp
ufw allow 80/tcp
ufw allow 443/tcp
ufw --force enable

step "fail2ban: 5 failed SSH logins in 10 minutes = 1 hour ban (11d)"
write_if_changed /etc/fail2ban/jail.d/lumavo.local <<'EOF' || true
[sshd]
enabled = true
backend = systemd
maxretry = 5
findtime = 10m
bantime = 1h
EOF
systemctl enable fail2ban
systemctl restart fail2ban

step "SSH: keys only, no root login, only $ADMIN_USER and deploy (11b)"
# 10- sorts before the cloud image's own files, and sshd uses the first value it reads.
write_if_changed /etc/ssh/sshd_config.d/10-lumavo.conf <<EOF || true
PasswordAuthentication no
KbdInteractiveAuthentication no
PermitRootLogin no
AllowUsers $ADMIN_USER deploy
X11Forwarding no
EOF
sshd -t
systemctl reload ssh

step "Done. Listening ports (Docker adds 80 and 443 after the first deploy; 127.0.0.1 is local only):"
ss -tlnH | awk '{print "  " $4}' | sort -u
echo
echo "Next: keep this SSH session open and test a new login in a second terminal (runbook)."
