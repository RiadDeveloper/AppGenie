# 🚀 AppGenie — Complete VPS Deployment Guide

A step-by-step, production-ready guide to deploying and self-hosting **AppGenie** (Web Studio + APK BuildServer) on any Linux Virtual Private Server (VPS) using Docker & Docker Compose.

---

## 📋 Table of Contents
1. [Server Requirements](#1-server-requirements)
2. [Initial VPS Preparation](#2-initial-vps-preparation)
3. [Installing Docker & Docker Compose](#3-installing-docker--docker-compose)
4. [Configuring the Firewall (UFW)](#4-configuring-the-firewall-ufw)
5. [Cloning & Running AppGenie](#5-cloning--running-appgenie)
6. [Accessing the Application](#6-accessing-the-application)
7. [Setting Up a Custom Domain & Free SSL (HTTPS)](#7-setting-up-a-custom-domain--free-ssl-https)
8. [Data Persistence & Backups](#8-data-persistence--backups)
9. [Updating AppGenie to the Latest Version](#9-updating-appgenie-to-the-latest-version)
10. [Troubleshooting & Useful Commands](#10-troubleshooting--useful-commands)

---

## 1. Server Requirements

| Component | Minimum | Recommended |
| :--- | :--- | :--- |
| **Operating System** | Ubuntu 22.04 / 24.04 LTS or Debian 12 | Ubuntu 24.04 LTS |
| **CPU** | 2 vCPUs | 2 to 4 vCPUs |
| **RAM** | 2 GB *(+ 2 GB Swap file)* | 4 GB or more |
| **Disk Space** | 20 GB SSD | 30 GB+ NVMe SSD |

> [!TIP]
> If your VPS has only 2 GB of RAM, set up a **Swap file** (instructions in [Section 10](#10-troubleshooting--useful-commands)) to prevent out-of-memory errors during APK builds.

---

## 2. Initial VPS Preparation

Log into your VPS as `root` via SSH:

```bash
ssh root@YOUR_SERVER_IP
```

Update the package list and upgrade existing packages:

```bash
sudo apt-get update && sudo apt-get upgrade -y
```

Install essential utility packages:

```bash
sudo apt-get install -y curl wget git tar unzip ufw nano
```

---

## 3. Installing Docker & Docker Compose

Install the official Docker engine and the Docker Compose plugin:

```bash
# 1. Install Docker packages
sudo apt-get install -y docker.io docker-compose-plugin

# 2. Enable Docker to start on boot
sudo systemctl enable --now docker

# 3. Verify installation
docker --version
docker compose version
```

---

## 4. Configuring the Firewall (UFW)

Protect your VPS while opening the ports needed for web traffic:

```bash
# 1. Allow SSH (CRITICAL: Do not lock yourself out!)
sudo ufw allow ssh

# 2. Allow Standard Web Ports (for HTTPS and HTTP)
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp

# 3. Allow Direct AppGenie Web Port (if accessing directly via IP:8888)
sudo ufw allow 8888/tcp

# 4. Enable the Firewall
sudo ufw enable

# 5. Check firewall status
sudo ufw status
```

---

## 5. Cloning & Running AppGenie

### Step 5.1: Clone the Repository
Clone the project repository to your desired directory (e.g. `/opt` or home directory):

```bash
cd /opt
git clone https://github.com/RiadDeveloper/AppGenie-Test-V2.git
cd AppGenie-Test-V2
```

### Step 5.2: Create the Environment File (Optional)
A template `.env.example` file is provided:

```bash
cp .env.example .env
```

Default settings in `.env`:
- `PORT=8888` — Port for the web editor.
- `BUILD_PORT=9990` — Port for the background APK BuildServer.
- `BUILD_SERVER_MAX_MEMORY=1024m` — Maximum RAM allocated to Android APK builds.
- `DATA_DIR=/app/data` — Persistent storage folder inside the container.

### Step 5.3: Build & Launch the Container
Start the container in detached (background) mode:

```bash
docker compose up -d --build
```

*(The initial build will compile the AppGenie source code and package the Docker image. This typically takes 3 to 5 minutes.)*

### Step 5.4: Verify the Container Status
Check that the container is healthy:

```bash
docker compose ps
```

You should see:
```text
NAME       IMAGE             COMMAND                  SERVICE    STATUS
appgenie   appgenie:latest   "/bin/bash /app/entr…"   appgenie   Up (healthy)
```

To view live container logs:
```bash
docker compose logs -f
```
*(Press `Ctrl + C` to exit log viewing without stopping the container).*

---

## 6. Accessing the Application

Once the container is running:

1. Open your web browser and navigate to:
   ```text
   http://YOUR_SERVER_IP:8888
   ```
2. You will see the AppGenie login screen.
3. Enter your email address to log in or create a project.
4. Test compiling an APK by opening a project and clicking **Build > Android App (.apk)**.

---

## 7. Setting Up a Custom Domain & Free SSL (HTTPS)

For production, you should put a reverse proxy in front of AppGenie so users can access it via `https://appgenie.yourdomain.com` with free, auto-renewing SSL certificates.

### Option A: Using Caddy (Recommended — Simplest & Fastest)

Caddy automatically provisions and renews SSL certificates from Let's Encrypt with zero configuration.

1. **Install Caddy:**
   ```bash
   sudo apt install -y debian-keyring debian-archive-keyring apt-transport-https curl
   curl -1sLf 'https://dl.cloudsmith.io/public/caddy/stable/gpg.key' | sudo gpg --dearmor -o /usr/share/keyrings/caddy-stable-archive-keyring.gpg
   curl -1sLf 'https://dl.cloudsmith.io/public/caddy/stable/debian.deb.txt' | sudo tee /etc/apt/sources.list.d/caddy-stable.list
   sudo apt update && sudo apt install caddy -y
   ```

2. **Configure your domain in `/etc/caddy/Caddyfile`:**
   ```bash
   sudo nano /etc/caddy/Caddyfile
   ```
   Replace the file contents with:
   ```caddy
   appgenie.yourdomain.com {
       reverse_proxy localhost:8888
   }
   ```
   *(Make sure your domain's DNS A-record points to your VPS IP address).*

3. **Restart Caddy:**
   ```bash
   sudo systemctl reload caddy
   ```
   *Your site is now securely available at `https://appgenie.yourdomain.com`!*

---

### Option B: Using Nginx + Certbot

If you already use Nginx:

1. **Install Nginx and Certbot:**
   ```bash
   sudo apt-get install -y nginx certbot python3-certbot-nginx
   ```

2. **Create the Nginx site configuration:**
   ```bash
   sudo nano /etc/nginx/sites-available/appgenie
   ```
   Paste the following configuration:
   ```nginx
   server {
       listen 80;
       server_name appgenie.yourdomain.com;

       location / {
           proxy_pass http://127.0.0.1:8888;
           proxy_set_header Host $host;
           proxy_set_header X-Real-IP $remote_addr;
           proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
           proxy_set_header X-Forwarded-Proto $scheme;

           # Allow large file uploads (media, extensions, projects)
           client_max_body_size 100M;
       }
   }
   ```

3. **Enable the site and obtain the SSL certificate:**
   ```bash
   sudo ln -s /etc/nginx/sites-available/appgenie /etc/nginx/sites-enabled/
   sudo nginx -t && sudo systemctl reload nginx
   sudo certbot --nginx -d appgenie.yourdomain.com
   ```

---

## 8. Data Persistence & Backups

All user accounts, project files, keystores, and database state are stored on your host VPS in:
```text
/opt/AppGenie-Test-V2/appgenie-data/
```

### Creating a Backup
To create a timestamped archive of all user data:
```bash
cd /opt/AppGenie-Test-V2
tar -czvf appgenie-backup-$(date +%F).tar.gz ./appgenie-data
```

### Restoring from a Backup
To restore data from an existing backup:
```bash
cd /opt/AppGenie-Test-V2
docker compose down
tar -xzvf appgenie-backup-YYYY-MM-DD.tar.gz
docker compose up -d
```

---

## 9. Updating AppGenie to the Latest Version

When you push new updates or bug fixes to GitHub, updating your VPS takes just three commands:

```bash
cd /opt/AppGenie-Test-V2

# 1. Pull the latest code
git pull origin main

# 2. Stop and rebuild container with new changes
docker compose down
docker compose up -d --build
```

> [!NOTE]
> All user accounts and projects in `./appgenie-data` remain completely intact during rebuilds and updates.

---

## 10. Troubleshooting & Useful Commands

### How to Create a 2 GB Swap File (For 2 GB RAM VPS)
If your VPS has only 2 GB of RAM, running large Android builds might run out of memory. Run these commands once to add 2 GB of virtual swap memory:
```bash
sudo fallocate -l 2G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
```

### Useful Management Commands
| Goal | Command |
| :--- | :--- |
| **View real-time logs** | `docker compose logs -f` |
| **Restart AppGenie** | `docker compose restart` |
| **Stop AppGenie** | `docker compose down` |
| **Start AppGenie** | `docker compose up -d` |
| **Check container resource usage** | `docker stats` |
| **Access container shell** | `docker compose exec appgenie /bin/bash` |
