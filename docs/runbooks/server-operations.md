# Server operations (demo server)

How the demo server at `lumavo.app` is built, deployed and run. First version from F-10; F-32 adds backup, restore and the recurring checks. The decisions behind every step are in `docs/features/F-10-demo-deployment.md` (decisions 1–14).

## What runs where

```
Internet ──► Caddy "web" (80, 443) ──► admin.lumavo.app  admin UI files; /v1/admin/* → api:8080
                                   ├─► tv.lumavo.app     player page;    /v1/player/* → api:8080
                                   ├─► auth.lumavo.app   keycloak:8080 (no /admin, no master realm)
                                   └─► lumavo.app        redirect to admin.
             api ──► postgres (database cms)      keycloak ──► postgres (database keycloak)
media.lumavo.app is Cloudflare R2, not this server.
```

| On the server | What it is |
| --- | --- |
| `/opt/lumavo/compose.yaml` | the stack; downloaded from GitHub by each deploy (source: `infra/prod/compose.yaml`) |
| `/opt/lumavo/.env` | domain and secrets; owner `deploy`, mode 600; a copy of every value is in Bitwarden |
| `/opt/lumavo/keycloak-bootstrap.env` | Keycloak's temporary admin; exists only until the first setup is finished |
| `/opt/lumavo/.release` | `IMAGE_TAG=<commit hash>` currently deployed |
| `/opt/lumavo/deploys.log` | one line per deploy: time and commit |
| `/usr/local/bin/lumavo-deploy` | the deploy script (source: `infra/prod/deploy.sh`) |
| `/usr/local/bin/lumavo` | shortcut for `docker compose` with the right files: `lumavo ps`, `lumavo logs -f api` |
| Docker volumes `lumavo_postgres_data`, `lumavo_caddy_data` | **all data** and the TLS certificates; never delete them (`docker compose down -v`, `docker volume prune`) |

Users: `ubuntu` (you; `sudo`) and `deploy` (owns `/opt/lumavo`, runs Docker; its SSH key can only run the deploy script).

## First setup (or rebuilding the server)

Rebuilding a lost server is the same list. Without backups (until F-32) a rebuilt server starts with empty databases.

### 1. DNS

In Cloudflare → `lumavo.app` → DNS → Records, add for each of `@` (the bare domain), `admin`, `tv`, `auth`:

- type `A`, content = the server's IPv4, **Proxy status: DNS only** (grey cloud)
- type `AAAA`, content = the server's IPv6, DNS only

Check from the laptop: `Resolve-DnsName admin.lumavo.app` shows the server's addresses. Caddy can only get certificates once this works.

### 2. First login as `ubuntu`

```powershell
ssh ubuntu@<IPv4>
```

The first connection asks to trust the server's host key; answer `yes`. If OVH sent a password instead of using your key, log in with it once and add your key (`ssh-copy-id` is not on Windows; paste the content of `~\.ssh\id_ed25519.pub` into `~/.ssh/authorized_keys` on the server), then log in again with the key. The setup script refuses to run while `ubuntu` has no key.

### 3. Deploy key (on the laptop)

A second key pair, only for GitHub Actions. No passphrase (a workflow can't type one); its power is limited by the server.

```powershell
ssh-keygen -t ed25519 -N '""' -C "lumavo-deploy" -f $env:USERPROFILE\.ssh\lumavo-deploy
```

`lumavo-deploy` (private) goes into GitHub in step 6, then into Bitwarden; `lumavo-deploy.pub` goes to the server now.

### 4. Copy the setup files and run the script

From the repository root on the laptop:

```powershell
scp -r infra/prod $env:USERPROFILE\.ssh\lumavo-deploy.pub ubuntu@<IPv4>:~/
ssh ubuntu@<IPv4>
```

On the server:

```bash
sudo bash ~/prod/setup-server.sh ~/lumavo-deploy.pub
```

It installs Docker, journald limits, swap, the `deploy` user with the forced-command key, the update and reboot timer, firewall, fail2ban, the SSH lockdown, and creates `/opt/lumavo/.env` with fresh random secrets. Safe to rerun.

**Before closing this SSH session**, open a second terminal and check that you can still log in: `ssh ubuntu@<IPv4>`. If not, fix it from the open session (`/etc/ssh/sshd_config.d/10-lumavo.conf`).

### 5. Secrets into Bitwarden

```bash
sudo cat /opt/lumavo/.env /opt/lumavo/keycloak-bootstrap.env
```

Create a Bitwarden item "Lumavo demo server" and paste every line into it (a secure note, or custom fields). Close the terminal output afterwards (`clear`).

### 6. GitHub Environment `demo`

GitHub → repository → Settings → Environments → New environment `demo`:

- **Deployment branches and tags:** Selected branches → add `main`.
- **Environment secrets:**
  - `DEPLOY_HOST`: the server's IPv4
  - `DEPLOY_SSH_KEY`: the whole content of `~\.ssh\lumavo-deploy` (the file **without** `.pub`)
  - `DEPLOY_KNOWN_HOSTS`: the server's host key line. On the laptop: `ssh-keyscan -t ed25519 <IPv4>`; compare its fingerprint (`ssh-keyscan -t ed25519 <IPv4> | ssh-keygen -lf -`) with the one the server shows (`ssh-keygen -lf /etc/ssh/ssh_host_ed25519_key.pub`), then paste the line (`<IPv4> ssh-ed25519 AAAA...`).

Then put the deploy private key into Bitwarden too, and delete it from the laptop (`Remove-Item ~\.ssh\lumavo-deploy`); the `.pub` can stay.

### 7. First deploy

Merge to `main` (or Actions → Deploy → Run workflow on `main`). The images job pushes `ghcr.io/tek0t0/lumavo-api`, `-web`, `-keycloak`.

The server pulls without credentials, so the three packages must be **public**: GitHub → your profile → Packages → each `lumavo-*` package → Package settings → Change visibility → Public. If the first deploy failed at "pull access denied", do this and re-run the failed job.

Watch it on the server: `lumavo ps`, `lumavo logs -f`. The first Keycloak start takes 1–2 minutes (database setup and realm import); Caddy fetches the certificates within seconds of the first request.

### 8. Keycloak: permanent admin (decision 12a)

The admin console is not public. Open an SSH tunnel from the laptop and keep it open:

```powershell
ssh -L 8081:127.0.0.1:8081 ubuntu@<IPv4>
```

1. Browser: `http://localhost:8081/admin`, log in with the bootstrap admin from `keycloak-bootstrap.env`.
2. Realm `master` → Users → Add user: your own admin name (not `admin`), email verified on → Create → Credentials → Set password (long random, from Bitwarden's generator; Temporary off) → Role mapping → Assign role → filter "realm roles" → `admin`.
3. Log out, log in as the new admin. Users → the new admin → Required user actions → **Configure OTP**, or set it up at once: top right → Manage account → Account security → Signing in → Set up authenticator application. Save its recovery codes in Bitwarden.
4. Users → `bootstrap-admin` → Delete.
5. On the server: `sudo rm /opt/lumavo/keycloak-bootstrap.env` (Keycloak needs it only for its very first start). Remove it from the Bitwarden item too.

### 9. Your app account (decision 12b) and the M0 check

Still in the console, switch to realm **signage** → Users → Add user: username, email, first and last name, **Email verified on** → Create → Credentials → Set password (Temporary off) → Details → Required user actions → **Configure OTP** → Save.

Open `https://admin.lumavo.app`, log in, set up the authenticator app when asked. You should see your organization, role `ORG_ADMIN` and plan `FREE`: that is the M0 exit check.

### 10. Checks from outside

From the laptop:

- `https://lumavo.app`, `https://admin.lumavo.app`, `https://tv.lumavo.app`, `https://auth.lumavo.app/realms/signage/account` open with a valid certificate (padlock).
- `https://auth.lumavo.app/admin/` answers 404; the login page has no "Register" link.
- `ssh -o PubkeyAuthentication=no ubuntu@<IPv4>` is refused (`Permission denied (publickey)`), and so is `ssh root@<IPv4>`.
- Open ports: `Test-NetConnection <IPv4> -Port 5432` and `-Port 8081` fail; 22, 80 and 443 succeed. (A full scan: `nmap -Pn <IPv4>` from any machine with nmap.)
- Keycloak memory: `docker stats --no-stream` on the server; note the value in the F-10 feature file (warn above 70 % of server memory).

## Accounts for other people (decision 12c)

For a reviewer, the pilot bar or a potential customer, one account per person, about 2 minutes:

1. Tunnel and console as in step 8 (your permanent admin), realm **signage**.
2. Users → Add user: email as username or a short name, email, first and last name, **Email verified on** → Create.
3. Credentials → Set password: generated in Bitwarden, **Temporary on** (they choose their own at the first login).
4. Send the username and the temporary password through two different channels (for example email and a chat message), never together, and never in a public place.
5. Their first login creates their own organization (`ORG_ADMIN`).

To revoke: Users → the user → Enabled off (or Delete). Their organization's data stays in the `cms` database until the account deletion flow exists (Public launch gate).

## Everyday operations

```bash
lumavo ps                                  # containers, health, image tag
lumavo logs -f api                         # follow one service (api, web, keycloak, postgres)
journalctl -t lumavo-api-1 --since "2 hours ago"     # older logs, kept 30 days (decision 14)
journalctl -t lumavo-web-1 --since today | grep '"status":5'   # Caddy access log, server errors
cat /opt/lumavo/.release                   # commit currently deployed
tail /opt/lumavo/deploys.log               # deploy history
docker stats --no-stream                   # memory and CPU per container
lumavo restart api                         # restart one service
lumavo exec postgres psql -U postgres -d cms       # database shell (also: -d keycloak)
```

Keycloak login events (who logged in, from where, failed attempts) are kept 6 months: console → realm signage → Events.

### Rollback

GitHub → Actions → Deploy → Run workflow → branch `main`, `sha` = the commit hash to go back to (from `deploys.log` or the commit history of `main`). It skips the build and deploys that commit's images and compose file. Without GitHub: on the server, `sudo -u deploy lumavo-deploy deploy <hash>`.

A rollback does not undo database migrations: Flyway migrations only move forward. If a release added a migration, fix forward with a new release instead.

### Reboots and updates

Security updates install daily on their own. If one needs a reboot, the server reboots in the weekly window, **Monday 04:00 Bulgarian time**; all containers start again by themselves (`restart: unless-stopped`). TVs keep playing from their cache meanwhile.

For a critical, actively exploited vulnerability, don't wait for Monday:

```bash
ls /var/run/reboot-required && sudo reboot      # then: lumavo ps (all healthy after 1–2 minutes)
```

Check the timer: `systemctl list-timers lumavo-reboot-if-required.timer`.

Docker itself (from Docker's repository) is not updated automatically: `sudo apt-get update && sudo apt-get install --only-upgrade docker-ce docker-ce-cli containerd.io docker-compose-plugin` now and then.

### Rotating a secret

- `CMS_DB_PASSWORD` or `KEYCLOAK_DB_PASSWORD`: generate one (`openssl rand -hex 32`), set it in the database first (`lumavo exec postgres psql -U postgres -c "ALTER ROLE cms PASSWORD '<new>'"`), then in `/opt/lumavo/.env` (`sudo -u deploy nano /opt/lumavo/.env`), then `lumavo up -d` (recreates the containers that use it), then Bitwarden.
- Deploy key: generate a new pair (step 3), rerun `setup-server.sh` with the new `.pub`, replace `DEPLOY_SSH_KEY` in GitHub.
- Keycloak admin password: in the console (your admin → Credentials).

## Rules

- Only Caddy publishes ports to the internet. Docker's published ports bypass the `ufw` firewall, so never add `ports:` to another service; a `127.0.0.1:` binding (as Keycloak's console port) stays local.
- Never `docker compose down -v` or `docker volume prune` on this server: the volumes hold all data and the certificates.
- Secrets live only in `/opt/lumavo/.env` and Bitwarden. Never in the repository, a chat, or a GitHub secret other than the deploy key.
- Changes to the realm after the first start are made by hand in the console (the realm file is imported only once). Write them down here, under a "Realm changes" heading, and in `signage-realm.json` for new installs.
