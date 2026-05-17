# 🏫 EazySchool — Enterprise Learning Management System

> A full-stack Spring Boot LMS with role-based access control, JWT REST API, attendance tracking, Caffeine caching, email notifications, and a responsive Thymeleaf UI — backed by H2 (local) or PostgreSQL (production).

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| 🖥️ Backend | Spring Boot 3.3.3, Spring MVC, Spring Security 6 |
| 🔐 Auth | Form-based login (Thymeleaf) + JWT (REST API), BCrypt, RBAC |
| 🤖 REST API | Spring MVC `@RestController` + JWT, Swagger/OpenAPI |
| 🗄️ Database | H2 in-memory (default) / PostgreSQL (Docker/production) |
| 📊 Caching | Caffeine (local) / configurable for Redis |
| 📧 Email | Spring Mail (optional — enabled via env vars) |
| 📄 API Docs | Springdoc OpenAPI / Swagger UI |
| 🎛️ Templates | Thymeleaf 3 + Bootstrap 5 + Chart.js + Font Awesome |
| 🐳 DevOps | Docker, docker-compose, GitHub Actions CI |
| ☕ Language | Java 21 |

---

## ✨ Features

### 👥 User Management & Auth
- Student registration / login (form-based + JWT API)
- RBAC: **ADMIN** and **STUDENT** roles
- BCrypt password hashing, Spring Security 6 integration
- Dual security chains: form-login for web UI, stateless JWT for REST API

### 📊 Dashboard & Analytics
- Real-time stats from database: total students, courses, holidays, open contacts
- Course listing from DB (replaces static mock data)
- Chart.js visualizations for attendance and exam scores

### 📅 Attendance Management
- `Attendance` entity with `PRESENT`, `ABSENT`, `LATE` statuses
- REST endpoints: mark attendance (Admin), view by student, summary with percentage
- Per-course, per-student date-range queries

### 📚 Course & Holiday Catalog
- Dynamic course listing (Caffeine-cached, 10 min TTL)
- Holiday browsing by type: `FESTIVAL` and `FEDERAL` (cached)
- Public REST API for both

### 📬 Contact & Email Notifications
- Contact form with validation + status tracking (OPEN/CLOSE)
- Admin panel to view and close contact messages
- Email confirmation to sender + admin notification (when SMTP is configured)

### 🛠️ Developer Tools
- Swagger UI at `/swagger-ui.html`
- Actuator health at `/actuator/health`
- H2 console at `/h2-console` (local dev)
- Environment-based config profiles (`dev` / `prod`)

---

## 📁 Project Structure

```
SchoolPortal/
├── src/main/java/com/example/example1/
│   ├── AbcApplication.java            ← Entry point (@EnableCaching + @EnableJpaAuditing)
│   ├── api/                           ← REST API layer (JWT-protected)
│   │   ├── AuthApiController.java     ← POST /api/v1/auth/login, /register
│   │   ├── StudentApiController.java  ← GET /api/v1/courses, /holidays
│   │   ├── AdminApiController.java    ← Admin stats, contacts, students
│   │   └── AttendanceApiController.java ← Attendance CRUD
│   ├── config/
│   │   ├── ProjectSecurityConfig.java ← Dual filter chains (API + Web)
│   │   ├── DataInitializer.java       ← Seeds roles, admin user, holidays, courses
│   │   └── WebConfig.java
│   ├── controller/                    ← Thymeleaf MVC controllers
│   │   ├── DashboardController.java   ← Real DB stats
│   │   ├── ContactController.java
│   │   ├── CourseController.java
│   │   ├── HolidayController.java
│   │   ├── HomeController.java
│   │   └── LoginController.java
│   ├── dto/                           ← Java Records
│   │   ├── AuthRequest.java
│   │   ├── RegisterRequest.java
│   │   └── AuthResponse.java
│   ├── model/                         ← JPA Entities
│   │   ├── Person.java                ← User with Roles + Address
│   │   ├── Attendance.java            ← Student attendance (PRESENT/ABSENT/LATE)
│   │   ├── Course.java
│   │   ├── Holiday.java               ← FESTIVAL / FEDERAL enum type
│   │   ├── Contact.java               ← Contact messages
│   │   ├── Roles.java
│   │   ├── Address.java
│   │   └── BaseEntity.java            ← JPA auditing (createdAt, createdBy...)
│   ├── repository/                    ← Spring Data JPA repositories
│   ├── security/
│   │   ├── JwtUtil.java               ← Token generation + validation
│   │   └── JwtAuthFilter.java         ← OncePerRequestFilter for /api/**
│   └── service/
│       ├── PersonService.java
│       ├── ContactService.java        ← Saves + triggers email notification
│       ├── AttendanceService.java
│       └── EmailService.java          ← Spring Mail (gracefully skips if unconfigured)
├── src/main/resources/
│   ├── application.properties         ← Env-var-driven config
│   ├── application-dev.yml            ← H2 + debug logging
│   ├── application-prod.yml           ← PostgreSQL + production settings
│   └── templates/                     ← Thymeleaf HTML templates
│       ├── home.html, dashboard.html, courses.html, holidays.html
│       ├── contact.html, about.html, login.html, error.html
│       └── header.html, footer.html
├── src/test/java/                     ← Unit tests (Mockito)
│   └── com/example/example1/service/
│       ├── PersonServiceTest.java
│       └── ContactServiceTest.java
├── Dockerfile                         ← Multi-stage Java 21 build
├── docker-compose.yml                 ← Backend + PostgreSQL
└── .github/workflows/ci.yml          ← GitHub Actions CI
```

---

## 🚀 Quick Start — Running Locally (No Docker)

> The backend uses **H2 in-memory database** by default. No PostgreSQL needed for local dev.

### Step 1 — Start the Backend

```bash
cd SchoolPortal

# Windows (PowerShell / CMD):
.\mvnw.cmd spring-boot:run

# Mac / Linux:
./mvnw spring-boot:run
```

Backend starts at → **http://localhost:7000**

| URL | Description |
|---|---|
| `http://localhost:7000` | Home page |
| `http://localhost:7000/swagger-ui.html` | REST API docs (Swagger) |
| `http://localhost:7000/actuator/health` | Health check |
| `http://localhost:7000/h2-console` | H2 DB browser |

### Default Seeded Accounts

| Role | Email | Password |
|---|---|---|
| ADMIN | `admin@school.com` | `admin123` |

---

## 🐳 Docker — Full Stack (Backend + PostgreSQL)

```bash
cd SchoolPortal

# Build and start all services:
docker-compose up --build

# Stop:
docker-compose down

# Stop and remove all data:
docker-compose down -v
```

| Service | URL |
|---|---|
| Backend | http://localhost:7000 |
| Swagger UI | http://localhost:7000/swagger-ui.html |
| Health | http://localhost:7000/actuator/health |
| PostgreSQL | localhost:5432 |

---

## 🔐 REST API Reference

All REST endpoints live under `/api/v1/`. Use JWT tokens for protected endpoints:

```
Authorization: Bearer <token>
```

### Auth Endpoints (Public)

| Method | URL | Description |
|---|---|---|
| `POST` | `/api/v1/auth/login` | Login → returns JWT |
| `POST` | `/api/v1/auth/register` | Register new student → returns JWT |

**Login request:**
```json
{ "email": "admin@school.com", "password": "admin123" }
```

**Response:**
```json
{ "token": "eyJ...", "name": "Admin", "email": "admin@school.com", "role": "ADMIN" }
```

### Public Endpoints (No auth needed)

| Method | URL | Description |
|---|---|---|
| `GET` | `/api/v1/courses` | List all courses (cached) |
| `GET` | `/api/v1/holidays` | List all holidays (cached) |
| `GET` | `/api/v1/holidays/{type}` | Filter by FESTIVAL or FEDERAL |

### Student Endpoints (JWT required)

| Method | URL | Description |
|---|---|---|
| `GET` | `/api/v1/attendance/student/{id}` | Attendance records for a student |
| `GET` | `/api/v1/attendance/student/{id}/summary` | Present/absent count + percentage |

### Admin Endpoints (ADMIN role + JWT)

| Method | URL | Description |
|---|---|---|
| `GET` | `/api/v1/admin/dashboard/stats` | Live counts: students, courses, holidays, open contacts |
| `GET` | `/api/v1/admin/contacts` | All open contact messages |
| `PATCH` | `/api/v1/admin/contacts/{id}/close` | Close a contact message |
| `GET` | `/api/v1/admin/students` | List all registered students |
| `POST` | `/api/v1/attendance/mark` | Mark attendance (studentId, courseId, date, status) |
| `GET` | `/api/v1/attendance/range` | All attendance between two dates |

---

## ⚙️ Environment Variables

All variables have defaults for local dev. Override for production:

| Variable | Default | Description |
|---|---|---|
| `PORT` | `7000` | Server port |
| `DB_URL` | `jdbc:h2:mem:schoolportal` | Database JDBC URL |
| `DB_DRIVER` | `org.h2.Driver` | JDBC driver |
| `DB_USER` | `sa` | Database username |
| `DB_PASSWORD` | *(empty)* | Database password |
| `DB_DIALECT` | `org.hibernate.dialect.H2Dialect` | Hibernate dialect |
| `JWT_SECRET` | *(built-in base64 key)* | **Change in production!** |
| `JWT_EXPIRATION` | `86400000` | JWT TTL in ms (24 hours) |
| `MAIL_HOST` | *(empty — mail disabled)* | SMTP host (e.g. smtp.gmail.com) |
| `MAIL_USERNAME` | *(empty)* | SMTP username |
| `MAIL_PASSWORD` | *(empty)* | SMTP password / App password |

---

## 🏗️ Building for Production

```bash
# Windows:
.\mvnw.cmd clean package -DskipTests

# Mac / Linux:
./mvnw clean package -DskipTests

# Output: target/eazy-school-1.0.0.jar
java -jar target/eazy-school-1.0.0.jar
```

---

## 🧪 Running Tests

```bash
# Windows:
.\mvnw.cmd test

# Mac / Linux:
./mvnw test
```

Tests cover `PersonService` (create user, password encoding, role assignment) and `ContactService` (status setting, email trigger, DB persistence) using Mockito.

---

## 📖 See Also

- [PREREQUISITES.md](./PREREQUISITES.md) — What to install before running
- [DEPLOY.md](./DEPLOY.md) — How to deploy to Render, Railway, and VPS

---

*Built with ❤️ using Spring Boot 3.3.3 + Spring Security 6 + Thymeleaf + Java 21*
