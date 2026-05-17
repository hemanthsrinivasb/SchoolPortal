# 📋 Prerequisites

Everything you need to install before running EazySchool LMS.

---

## 🖥️ Option A — Local Development (No Docker)

### 1. 🟤 Java 21

The backend requires **Java 21** (LTS).

**Windows:**
```powershell
# Download from https://adoptium.net (Temurin JDK 21)
# Or via Winget:
winget install EclipseAdoptium.Temurin.21.JDK
```

**Mac:**
```bash
brew install --cask temurin@21
```

**Linux:**
```bash
curl -fsSL https://adoptium.net/installation/linux/ | sh
```

**Verify:**
```bash
java -version
# Expected: openjdk version "21.x.x"
```

---

### 2. 📦 Maven (optional — project includes Maven Wrapper)

The project ships with `mvnw` / `mvnw.cmd` — Maven is not required globally. If you want it:

**Windows:**
```powershell
winget install Apache.Maven
```

**Verify:**
```bash
mvn -version
# Expected: Apache Maven 3.x.x
```

---

### ✅ Local Dev Checklist

| Tool | Required | Notes |
|---|---|---|
| Java 21 | ✅ Required | LTS — older versions not supported |
| Maven | ⚡ Optional | `mvnw` wrapper included |
| PostgreSQL | ❌ Not needed | H2 in-memory DB used by default |
| Docker | ❌ Not needed | Only for Docker option |

### H2 Console (local dev)
When running locally, the H2 browser console is available at:
```
http://localhost:7000/h2-console
JDBC URL:  jdbc:h2:mem:schoolportal
Username:  sa
Password:  (leave empty)
```

### Default Admin Account (seeded on startup)
```
Email:    admin@school.com
Password: admin123
```

---

## 🐳 Option B — Docker Compose (Recommended for Production-Like Testing)

Docker handles everything — database and backend in containers.

### 1. 🐳 Docker Desktop

**Download:** https://www.docker.com/products/docker-desktop/

- Windows / Mac: Install Docker Desktop
- Linux: Install Docker Engine + docker-compose plugin

**Verify:**
```bash
docker --version           # Expected: Docker version 24.x+
docker compose version     # Expected: Docker Compose version v2.x
```

> ⚠️ On Windows, Docker Desktop requires WSL 2. Docker Desktop will prompt you to install it if needed.

### 2. Run the stack

```bash
cd SchoolPortal
docker-compose up --build
```

This starts:
- PostgreSQL 16 (Alpine) on port 5432
- EazySchool backend on port 7000

**No Java or Maven installation needed** — everything runs inside Docker.

### ✅ Docker Checklist

| Tool | Required | Notes |
|---|---|---|
| Docker Desktop | ✅ Required | v24+ |
| WSL 2 (Windows only) | ✅ Required | Docker Desktop installs it |
| Java | ❌ Not needed | Runs inside Docker |
| Maven | ❌ Not needed | Runs inside Docker |

---

## 📧 Email Notifications (Optional)

Email is disabled by default. To enable:

1. Create a Gmail App Password: https://myaccount.google.com/apppasswords
2. Set these environment variables before starting:

```bash
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your-email@gmail.com
MAIL_PASSWORD=your-16-char-app-password
```

Or via `docker-compose.yml` (uncomment the mail env vars section).

---

## 🔑 JWT Secret

The default JWT secret works for local development. **For production, always set your own:**

```bash
# Generate a secure base64 secret:
openssl rand -base64 64
# Set it as environment variable: JWT_SECRET=<your-generated-secret>
```

---

## 🌐 Port Reference

| Service | Port | URL |
|---|---|---|
| Backend | 7000 | http://localhost:7000 |
| Swagger UI | 7000 | http://localhost:7000/swagger-ui.html |
| H2 Console | 7000 | http://localhost:7000/h2-console |
| Actuator Health | 7000 | http://localhost:7000/actuator/health |
| PostgreSQL (Docker) | 5432 | localhost:5432 |

---

## 🛠️ IDE Recommendations

| IDE | Setup |
|---|---|
| **IntelliJ IDEA** (recommended) | Open `SchoolPortal` as Maven project. Enable annotation processing for Lombok. |
| **VS Code** | Install "Extension Pack for Java" + "Spring Boot Extension Pack". |
| **Eclipse** | Import as Maven project. Install Lombok Eclipse agent. |

### Lombok in IntelliJ
1. `File → Settings → Build → Compiler → Annotation Processors`
2. ✅ Enable annotation processing
3. Install the Lombok plugin: `Plugins → search "Lombok"`

---

## 🆘 Common Issues

| Problem | Solution |
|---|---|
| `java.lang.UnsupportedClassVersionError` | Wrong Java version. Ensure Java 21 is active: `java -version` |
| `Connection refused` on port 7000 | Backend not started. Run `./mvnw spring-boot:run` |
| `401 Unauthorized` on REST API | JWT required. Login first via `POST /api/v1/auth/login` |
| H2 Console not accessible | Use JDBC URL `jdbc:h2:mem:schoolportal` (not the default shown in the form) |
| Docker build fails | Ensure Docker Desktop is running and WSL 2 is installed (Windows) |
| PostgreSQL container not healthy | Wait 10–20 seconds; the backend waits for the health check |
| Mail not sending | Expected if MAIL_HOST is not set — emails are silently skipped |
