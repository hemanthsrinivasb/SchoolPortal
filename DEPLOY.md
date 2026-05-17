# 🚀 Deployment Guide

How to deploy EazySchool LMS to the internet — backend and database.

---

## 🗺️ Deployment Architecture

```
Users (Browser)
     │
     ▼
[Backend — Render / Railway]   ←── Spring Boot (Thymeleaf UI + REST API)
     │
     └── [PostgreSQL — Neon / Render DB / Railway DB]
```

> 💡 This is a monolithic Spring Boot app — the Thymeleaf frontend and REST API are served from the same process. No separate frontend server is needed.

---

## ☁️ Backend Deployment

### Recommended: Render (Free Tier)

**Step 1 — Set up PostgreSQL on Render**

1. Go to https://render.com → New → PostgreSQL
2. Name: `eazy-school-db`
3. Plan: Free
4. Copy the **Internal Database URL** (format: `postgresql://user:pass@host/db`)

**Step 2 — Deploy Backend as Web Service**

1. New → Web Service → Connect your GitHub repo
2. Settings:

| Setting | Value |
|---|---|
| Name | `eazy-school` |
| Region | Pick closest to you |
| Root Directory | `SchoolPortal` |
| Runtime | Docker |
| Dockerfile path | `./Dockerfile` |

3. **Build command** (if not using Docker):
   ```
   ./mvnw clean package -DskipTests
   ```
4. **Start command** (if not using Docker):
   ```
   java -jar target/eazy-school-1.0.0.jar
   ```

**Step 3 — Environment Variables on Render**

Set these in Render dashboard → Environment tab:

```
PORT=7000
DB_URL=jdbc:postgresql://<render-postgres-host>/<db-name>
DB_DRIVER=org.postgresql.Driver
DB_USER=<render-postgres-user>
DB_PASSWORD=<render-postgres-password>
DB_DIALECT=org.hibernate.dialect.PostgreSQLDialect
JWT_SECRET=<generate-with: openssl rand -base64 64>
JWT_EXPIRATION=86400000
SPRING_PROFILES_ACTIVE=prod
```

**Step 4 — Your app will be live at:**
```
https://eazy-school.onrender.com
https://eazy-school.onrender.com/swagger-ui.html
https://eazy-school.onrender.com/actuator/health
```

---

### Alternative: Railway (Free Starter Plan)

Railway auto-detects Spring Boot.

1. Go to https://railway.app → New Project → Deploy from GitHub
2. Select your repo → set root directory to `SchoolPortal`
3. Railway auto-runs `./mvnw package` then `java -jar`
4. Add a PostgreSQL plugin: `+ New → Database → PostgreSQL`
5. Railway auto-sets `DATABASE_URL` — use it as `DB_URL`

```
DB_URL=${{Postgres.DATABASE_URL}}
DB_DRIVER=org.postgresql.Driver
DB_DIALECT=org.hibernate.dialect.PostgreSQLDialect
JWT_SECRET=<your-secret>
SPRING_PROFILES_ACTIVE=prod
```

---

## 🐳 Full Docker Deployment on a VPS

For full control on a VPS (DigitalOcean, Hetzner, AWS EC2):

**Step 1 — Provision a server**
- Hetzner CX21: 2 vCPU + 4 GB RAM (~€6/month) — best value
- DigitalOcean Droplet: 2 vCPU + 2 GB RAM (~$12/month)

**Step 2 — Install Docker**
```bash
curl -fsSL https://get.docker.com | sh
sudo usermod -aG docker $USER
```

**Step 3 — Clone and configure**
```bash
git clone https://github.com/your-username/SchoolPortal.git
cd SchoolPortal
```

Edit `docker-compose.yml` — change:
```yaml
POSTGRES_PASSWORD: <strong-password>
JWT_SECRET: <generate-secure-key>
```

**Step 4 — Start everything**
```bash
docker-compose up -d --build
```

**Step 5 — Nginx reverse proxy + SSL (optional)**
```bash
apt install nginx certbot python3-certbot-nginx

# Create /etc/nginx/sites-available/eazy-school:
server {
    server_name yourdomain.com;
    location / { proxy_pass http://localhost:7000; }
}

# Enable SSL:
certbot --nginx -d yourdomain.com
```

---

## 🗄️ Database Options

| Provider | Free Tier | Notes |
|---|---|---|
| **Neon** (PostgreSQL) | ✅ 0.5 GB free | Serverless, fastest setup |
| **Render PostgreSQL** | ✅ Free (expires 90 days) | Best for Render backend |
| **Railway PostgreSQL** | ✅ 100 hours/month free | Best for Railway backend |
| **Supabase** | ✅ 500 MB free | Includes dashboard + extras |

### Connecting Neon to your backend:

1. Sign up at https://neon.tech
2. Create a project → copy the connection string
3. Format: `postgresql://user:pass@ep-xxx.us-east-1.aws.neon.tech/neondb?sslmode=require`
4. Set as `DB_URL` environment variable

---

## 🔒 Production Security Checklist

Before going live:

- [ ] `JWT_SECRET` is a randomly generated 64+ byte base64 string
  ```bash
  openssl rand -base64 64
  ```
- [ ] `DB_PASSWORD` is a strong unique password
- [ ] `spring.h2.console.enabled=false` (set by `application-prod.yml`)
- [ ] `spring.jpa.show-sql=false` (set by `application-prod.yml`)
- [ ] HTTPS is enabled (via Render/Railway auto-SSL or Nginx + Let's Encrypt)
- [ ] `MAIL_PASSWORD` is set as a secret, not committed to git
- [ ] Add to `.gitignore`: `.env`, `*.jar`, `target/`

---

## 📊 Cost Summary

| Setup | Cost | Database |
|---|---|---|
| Render (backend) + Neon (DB) | **$0/month** | Neon free tier |
| Railway (backend) + Railway DB | **$0/month** | Railway free |
| VPS (Hetzner CX21) + Docker | **~€6/month** | PostgreSQL in Docker |

> 💡 **Recommended for portfolio:** Render (backend) + Neon (database) = completely free, publicly accessible, zero maintenance.

---

## 🔗 Useful Links

| Resource | URL |
|---|---|
| Render | https://render.com |
| Railway | https://railway.app |
| Neon (PostgreSQL) | https://neon.tech |
| Supabase | https://supabase.com |
| Hetzner VPS | https://www.hetzner.com/cloud |
| Docker Hub | https://hub.docker.com |
