# Infra / DevOps Assessment – server01

Linux server setup, hardening, web hosting, monitoring, troubleshooting, automation, documentation and Docker deployment, built on a VirtualBox VM (**server01**, Ubuntu Server 26.04.1 LTS, bridged network, IP 192.168.1.13).

## What is in this folder

| Folder / file | Contents |
|---|---|
| `docs/` | Infrastructure documentation (Word and PDF): architecture, installation steps, configuration, security controls, monitoring setup, troubleshooting notes, Docker deployment |
| `scripts/` | `healthcheck.sh` – server health report (Requirement 5) |
| `configs/` | Copies of the configuration files used on the server |
| `screenshots/` | Validation screenshots for Requirements 1 to 5 |
| `docker/` | Requirement 7: notes, commands and screenshots for the Nginx container |
| `commands.md` | Commands executed, by requirement |

## Requirement overview

| # | Requirement | Where to look |
|---|---|---|
| 1 | Server setup and hardening (users, SSH keys, password policy, sudo, root SSH disabled, UFW 22/80/443) | `docs/`, `commands.md`, `configs/00-hardening.conf` (SSH settings), `configs/50-cloud-init.conf`, `configs/sshd_config` (stock main file), `configs/pwquality.conf`, `configs/login-defs-excerpt.txt`, `configs/ufw-rules.txt`, `screenshots/req1_*` |
| 2 | Nginx web hosting, custom hostname `server01.test`, access and error logs | `configs/infra-assessment.conf`, `configs/index.html`, `screenshots/req2_validation.png` |
| 3 | Monitoring: Node Exporter, systemd service monitoring (nginx, ssh, rsyslog), Prometheus, Grafana dashboards | `configs/node-exporter.default`, `configs/prometheus.yml`, `configs/alert.rules.yml` (4 alert rules), `screenshots/req3_*` |
| 4 | Troubleshooting: website not accessible (nginx stopped) | `docs/` section 7, `screenshots/req4_*` |
| 5 | Automation: `healthcheck.sh` | `scripts/healthcheck.sh`, `screenshots/req5_healthcheck.png` |
| 6 | Infrastructure documentation | `docs/` |
| 7 | Docker deployment of Nginx | `docker/` |

## How to reproduce

The full list of commands is in `commands.md`. In short:

1. Create an Ubuntu Server VM (2 CPU, about 2 GiB RAM, about 12 GiB disk, bridged adapter) with OpenSSH enabled and hostname `server01`.
2. Create `adminuser` (sudo) and `appuser` (no sudo), set up SSH keys, then set `PasswordAuthentication no`, `PubkeyAuthentication yes` and `PermitRootLogin no` in `/etc/ssh/sshd_config.d/00-hardening.conf` (copy in `configs/00-hardening.conf`).
3. Enable UFW with default deny incoming and allow 22, 80 and 443.
4. Install Nginx and use `configs/infra-assessment.conf` as the server block and `configs/index.html` as the page (web root `/var/www/infra-assessment`).
5. Install `prometheus-node-exporter`, `prometheus` and Grafana, and apply `configs/node-exporter.default`, `configs/prometheus.yml` and `configs/alert.rules.yml` (copy it to `/etc/prometheus/`).
6. Run the health check:

```bash
chmod +x healthcheck.sh
./healthcheck.sh
```

## Viewing Grafana and Prometheus

Ports 9100, 9090 and 3000 are not opened in the firewall. Use an SSH tunnel from your laptop:

```bash
ssh -L 3000:localhost:3000 -L 9090:localhost:9090 adminuser@192.168.1.13
```

Then open `http://localhost:3000` (Grafana, dashboard "Node Exporter Full") and `http://localhost:9090` (Prometheus).

## Validate the web server

```bash
curl http://localhost
curl http://192.168.1.13
```

Both return the "Infra & DevOps Assessment" page. The hostname `server01.test` resolves through a hosts-file entry on the machines used for testing.
