# Commands executed

Commands are grouped by requirement. Run them on server01 as `adminuser` (with `sudo` where shown).

## Requirement 1 – Server setup and hardening

```bash
# Users
sudo adduser adminuser
sudo usermod -aG sudo adminuser
sudo adduser appuser

# SSH key-based authentication (from the admin laptop)
ssh-keygen -t ed25519
ssh-copy-id adminuser@192.168.1.13

# SSH hardening: drop-in file /etc/ssh/sshd_config.d/00-hardening.conf containing
#   PermitRootLogin no
#   PasswordAuthentication no
#   PubkeyAuthentication yes
#   MaxAuthTries 3
# (loads before 50-cloud-init.conf, which sets PasswordAuthentication yes, so these values win)
sudo nano /etc/ssh/sshd_config.d/00-hardening.conf
sudo sshd -t
sudo systemctl restart ssh

# Password policy
sudo apt install -y libpam-pwquality
sudo nano /etc/security/pwquality.conf        # minlen = 12, minclass = 3
sudo nano /etc/pam.d/common-password         # pam_pwquality.so retry=3
sudo nano /etc/login.defs                    # PASS_MAX_DAYS 90, PASS_MIN_DAYS 1, PASS_WARN_AGE 7
sudo chage -M 90 -m 1 -W 7 adminuser; sudo chage -M 90 -m 1 -W 7 appuser   # apply to existing users

# Firewall
sudo ufw default deny incoming
sudo ufw default allow outgoing
sudo ufw allow 22/tcp
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw enable

# Validation
id adminuser; id appuser
sudo -l -U adminuser
# Key-only login test (from the admin laptop)
ssh -o PasswordAuthentication=no -o PreferredAuthentications=publickey adminuser@192.168.1.13 'echo KEY LOGIN OK: user=$(whoami) host=$(hostname)'
sudo sshd -T | grep -E 'permitrootlogin|pubkeyauthentication|passwordauthentication'
sudo ufw status verbose
```

## Requirement 2 – Nginx

```bash
sudo apt update
sudo apt install -y nginx
sudo systemctl enable --now nginx

# Site: /etc/nginx/sites-available/infra-assessment (enabled with a symlink in sites-enabled)
sudo mkdir -p /var/www/infra-assessment
sudo nano /var/www/infra-assessment/index.html
sudo nano /etc/nginx/sites-available/infra-assessment
sudo ln -s /etc/nginx/sites-available/infra-assessment /etc/nginx/sites-enabled/
sudo nginx -t
sudo systemctl reload nginx

# Validation
curl http://localhost
curl http://192.168.1.13
curl http://server01.test
```

## Requirement 3 – Monitoring

```bash
sudo apt install -y prometheus-node-exporter
sudo nano /etc/default/prometheus-node-exporter
#   ARGS="--collector.systemd --collector.systemd.unit-include=(nginx|ssh|rsyslog).service"
sudo systemctl restart prometheus-node-exporter

sudo apt install -y prometheus
systemctl is-active prometheus

# Alert rules: /etc/prometheus/alert.rules.yml (ServiceDown, NodeExporterDown, HighDiskUsage, HighMemoryUsage)
sudo nano /etc/prometheus/alert.rules.yml
#   in /etc/prometheus/prometheus.yml under rule_files:  - "alert.rules.yml"
sudo nano /etc/prometheus/prometheus.yml
promtool check config /etc/prometheus/prometheus.yml
sudo systemctl restart prometheus

# Grafana: .deb downloaded on the laptop (slow VM downloads), copied with scp
scp grafana_13.3.2_linux_amd64.deb adminuser@192.168.1.13:~/
sudo dpkg -i ~/grafana*.deb
sudo systemctl enable --now grafana-server

# Check metrics
curl -s localhost:9100/metrics | grep -E 'node_boot_time_seconds|node_memory_MemTotal_bytes'
curl -s localhost:9100/metrics | grep node_systemd_unit_state

# Access Grafana and Prometheus through an SSH tunnel (laptop)
ssh -L 3000:localhost:3000 -L 9090:localhost:9090 adminuser@192.168.1.13
```

Grafana: add the Prometheus data source `http://localhost:9090`, then import dashboard ID 1860 (Node Exporter Full).

## Requirement 4 – Troubleshooting (website not accessible)

```bash
ping -c 3 192.168.1.13
curl -I http://localhost
curl -I http://192.168.1.13
sudo ss -tulpn | grep -E ':(80|443)\b'
systemctl status nginx
sudo journalctl -u nginx --no-pager | tail
sudo ufw status

# Fix
sudo nginx -t
sudo systemctl start nginx
systemctl is-active nginx
curl -I http://localhost
```

## Requirement 5 – Automation

```bash
chmod +x ~/healthcheck.sh
~/healthcheck.sh
```

## Requirement 7 – Docker

```bash
sudo apt -o Acquire::ForceIPv4=true install -y docker.io
sudo docker --version
sudo systemctl is-active docker
sudo docker run -d --name nginx -p 8080:80 nginx

sudo docker ps
curl -I http://localhost:8080
sudo docker logs nginx | tail -n 8
sudo docker inspect -f '{{.HostConfig.RestartPolicy.Name}}' nginx

sudo docker update --restart unless-stopped nginx
sudo docker inspect -f 'Restart policy: {{.HostConfig.RestartPolicy.Name}}' nginx
```
