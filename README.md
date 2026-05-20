# AI Smart Campus Platform

> **Full-stack AI-native campus OS** — intelligent tutoring, autonomous monitoring, digital twin forecasting, multimodal classroom, face-recognition attendance, voice chatbot, anomaly detection, Kafka event bus, and cloud-native deployment. Built on Spring Boot 3 + Spring AI + React 19 + TypeScript + OpenAI.

![Java](https://img.shields.io/badge/Java-25-ED8B00?style=flat&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.3.3-6DB33F?style=flat&logo=spring-boot)
![Spring AI](https://img.shields.io/badge/Spring_AI-1.0.0--M6-6DB33F?style=flat&logo=spring)
![React](https://img.shields.io/badge/React-19-61DAFB?style=flat&logo=react&logoColor=black)
![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?style=flat&logo=typescript&logoColor=white)
![Kafka](https://img.shields.io/badge/Apache_Kafka-231F20?style=flat&logo=apache-kafka)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-316192?style=flat&logo=postgresql&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-yellow.svg)

**24 JPA entities. 15 AI services. Event-driven Kafka bus. Voice-enabled chatbot. Face recognition attendance.**

---

## What Makes This Different

| Standard LMS | AI Smart Campus Platform |
|---|---|
| Manual grade entry | AI GPA prediction + risk alerts |
| Static timetables | AI constraint-based timetable generator |
| Basic attendance | Face recognition auto-attendance |
| Text chatbot | Voice AI chatbot (SpeechRecognition + TTS) |
| Manual reports | Autonomous daily campus monitor |
| No anomaly detection | AI detects grade drops, attendance fraud, grading outliers |
| No forecasting | Campus Digital Twin (attendance + dropout + faculty load) |
| Basic course materials | OCR notes + lecture audio summarization |
| No event bus | Kafka event-driven pipeline (attendance, grades, submissions) |
| Single Docker container | 7-service stack + k8s + ELK + Prometheus |

---

## Architecture

```
┌────────────────────────────────────────────────────────────────┐
│                 React 19 + TypeScript (Vite)                    │
│  Dashboard│Tutor│Predictions│Exams│CampusTwin│AnomalyDashboard  │
│  TimetableGenerator│Assignments│Grades│Notifications│Timetable  │
│  Voice Chatbot (SpeechRecognition + SpeechSynthesis)           │
└──────────────────────────┬─────────────────────────────────────┘
                           │ JWT REST + WebSocket (STOMP)
┌──────────────────────────▼─────────────────────────────────────┐
│              Spring Boot 3.3.3  (port 7000)                     │
│  15 REST API Controllers                                         │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │            Spring AI ChatClient (OpenAI gpt-4o-mini)       │  │
│  │  TutorService│PerformancePredictionService│ExamAiService  │  │
│  │  TimetableGeneratorService│CampusMonitorService(@Scheduled)│ │
│  │  CampusTwinService│AnomalyDetectionService│ChatbotService │  │
│  │  MultimodalClassroomService│FaceAttendanceService         │  │
│  └──────────────────────────────────────────────────────────┘  │
│  ┌───────────────────┐  ┌──────────────────────────────────┐   │
│  │  Kafka (9092)     │  │  WebSocket (STOMP)               │   │
│  │  campus-events    │  │  /ws → /queue/notifications      │   │
│  │  Attend│Grade│Sub │  └──────────────────────────────────┘   │
│  └───────────────────┘                                          │
└──────────────────────────┬─────────────────────────────────────┘
             │             │
┌────────────▼──────┐  ┌───▼────────────────────┐
│ campus-ai-service  │  │    PostgreSQL 16         │
│ Python FastAPI     │  │   24+ JPA Entities       │
│ port 8060          │  │   20+ Repositories       │
│ OCR│Face Recog│STT │  └────────────────────────┘
└────────────────────┘
```

---

## Tech Stack

| Layer | Technology | Version | Notes |
|---|---|---|---|
| Backend | Spring Boot | 3.3.3 | Java 25, Maven |
| AI | Spring AI | 1.0.0-M6 | ChatClient pattern |
| LLM | OpenAI API | — | `gpt-4o-mini` (configurable via `AI_MODEL`) |
| Auth | JWT + BCrypt | — | Spring Security 6 RBAC |
| Database | PostgreSQL 16 | prod | H2 for local dev |
| Cache | Caffeine | — | In-memory with 10m TTL |
| Event Bus | Apache Kafka | 7.5.0 | 3-topic campus event pipeline |
| Python ML | FastAPI | 0.111.0 | Whisper + pytesseract + face_recognition |
| Real-time | WebSocket STOMP | — | Live notifications push |
| Frontend | React | 19 | Vite 6 + TypeScript |
| Styling | TailwindCSS + DaisyUI | latest | Dark/light theme |
| Animation | Framer Motion | latest | AnimatePresence transitions |
| Charts | Recharts | latest | Line, Bar, Radar |
| State | Zustand | latest | Persisted auth store |
| DevOps | Docker Compose | v3.9 | 7-service stack |
| K8s | Kubernetes manifests | v1 | namespace + 5 deployments + ingress |
| Monitoring | Prometheus + Grafana | latest | /actuator/prometheus scrape |
| Logging | ELK Stack | 8.12.0 | Elasticsearch + Logstash + Kibana |
| CI/CD | GitHub Actions | — | Build + Docker Hub push on main |

---

## AI Features

### AI Tutor
- `TutorService`: explain any topic, generate MCQ/short-answer quizzes with per-answer evaluation, personalized study plans
- `TutorApiController` at `/api/v1/tutor`: explain, quiz, quiz submission with score
- **From Content** tab in Tutor.tsx: upload image → OCR + structured Markdown notes; upload audio → Whisper transcript + AI key points + review questions

### Performance Predictions + GPA Forecasting
- `PerformancePredictionService`: AI GPA prediction (0–10), confidence score, risk level (LOW/MEDIUM/HIGH/CRITICAL)
- At-risk student detection: attendance < 75% OR avg grade < 60%; ranked by risk score
- Weak subject identification: per-course trend analysis (IMPROVING/DECLINING/STABLE)
- `PerformancePredictionApiController` at `/api/v1/predictions`

### AI Exam Engine
- `ExamAiService`: generate MCQ/short-answer/mixed exams from topic + difficulty prompt
- AI auto-grading: per-answer evaluation with partial credit + feedback
- Levenshtein plagiarism detection O(n×m) across all exam submissions
- `ExamApiController` at `/api/v1/exams`

### AI Timetable Generator
- `TimetableGeneratorService`: constraint-based scheduling via AI — respects faculty availability, room capacity, course hours
- Generates conflict-free weekly timetable from faculty + room + course inputs
- `TimetableGeneratorApiController` at `/api/v1/ai-timetable`

### Autonomous Campus Monitor (Phase 7)
- `CampusMonitorService` with `@Scheduled`:
  - 7 AM weekdays: scans at-risk students, generates personalized AI intervention messages, sends in-app notifications
  - 6 PM weekdays: AI executive summary report broadcast to all admins
  - 7-day cooldown per student prevents spam
- Manual trigger: `POST /api/v1/campus-monitor/interventions/trigger-scan`
- `CampusIntervention` entity persists all interventions with type, AI message, status

### Campus Digital Twin (Phase 8)
- `CampusTwinService`:
  - **Attendance Forecast**: last 4 weeks attendance by day-of-week → AI predicts next N weeks with confidence intervals
  - **Dropout Risk Monitor**: per-student classification (NONE/LOW/MEDIUM/HIGH) based on grade + attendance trajectory
  - **Faculty Load Forecast**: timetable hours vs maxHoursPerWeek → highlights overloaded faculty
- `CampusTwinApiController` at `/api/v1/campus-twin`
- `CampusTwin.tsx`: LineChart (attendance), table (dropout risk), horizontal BarChart (faculty load)

### Anomaly Detection Engine (Phase 14)
- `AnomalyDetectionService` + `@Scheduled(cron = "0 0 2 * * SUN")` weekly scan:
  - **Grade Drops**: flags > 25-point drop between consecutive grades
  - **Attendance Fraud**: flags 100% attendance over 30+ days (statistically unlikely)
  - **Grading Outliers**: flags courses with avg grade > 92% or < 40% across 10+ students
- AI explanation for each anomaly; severities: LOW/MEDIUM/HIGH
- `AnomalyDetectionApiController` at `/api/v1/anomalies`
- `AnomalyDashboard.tsx`: severity summary, expandable anomaly cards with AI explanations, resolve button

### Multimodal AI Classroom (Phase 10A)
- `MultimodalClassroomService`:
  - OCR via campus-ai-service → AI structures raw text into Markdown notes
  - Audio via Whisper (campus-ai-service) → AI generates key points, main concepts, review questions
- Frontend: 4th "From Content" tab in Tutor.tsx with file-upload dropzone for both modes

### Face Recognition Attendance (Phase 10B)
- Python `campus-ai-service` (port 8060): `face_recognition` library, embeddings stored in SQLite, confidence threshold 0.55
- `FaceAttendanceService`: enroll face, recognize + auto-mark attendance
- `MultimodalApiController` at `/api/v1/multimodal`: `/face/enroll`, `/face/scan`

### Voice Campus Chatbot (Phase 15)
- `ChatPanel.tsx` upgraded with:
  - `SpeechRecognition` API: mic button + push-to-talk with Space bar
  - `SpeechSynthesis` API: AI responses read aloud; toggle on/off
  - Voice settings drawer: rate slider (0.5–2x), voice selection from system voices
  - Recording pulse animation; auto-fill textarea from transcript

### Role-Aware Campus Chatbot (RAG)
- `CampusChatbotService` injects context based on role:
  - STUDENT: timetable, attendance %, grades, upcoming assignments, notifications
  - ADMIN: aggregate student count, at-risk count, contact messages, exam stats
- Real-time responses via WebSocket STOMP + REST fallback

### Kafka Event Bus (Phase 13)
- `CampusEventProducer` publishes: `ATTENDANCE_MARKED`, `GRADE_UPDATED`, `ASSIGNMENT_SUBMITTED`
- `CampusEventConsumer`: routes events, maintains in-memory counters, notifies admins on assignment submission
- Admin endpoint: `GET /api/v1/admin/event-stats` — live event counters
- Dashboard "Live Event Feed" auto-refreshes every 30s

---

## API Reference

### Auth
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/auth/login` | Login → JWT token |
| POST | `/api/v1/auth/register` | Register new student |

### AI Endpoints
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/tutor/explain` | AI topic explanation |
| POST | `/api/v1/tutor/quiz` | Generate MCQ quiz |
| POST | `/api/v1/tutor/quiz/{id}/submit` | Submit + auto-grade quiz |
| POST | `/api/v1/tutor/study-plan` | AI personalized study plan |
| POST | `/api/v1/predictions/gpa` | AI GPA prediction |
| GET | `/api/v1/predictions/at-risk` | At-risk student list |
| POST | `/api/v1/ai-timetable/generate` | AI timetable generation |
| POST | `/api/v1/campus-monitor/interventions/trigger-scan` | Manual at-risk scan |
| GET | `/api/v1/campus-twin/dashboard` | Full campus digital twin |
| POST | `/api/v1/anomalies/scan` | Manual anomaly scan |
| GET | `/api/v1/anomalies/reports` | Unresolved anomaly reports |
| POST | `/api/v1/multimodal/extract-notes` | OCR image → structured notes |
| POST | `/api/v1/multimodal/summarize-lecture` | Audio → lecture summary |
| POST | `/api/v1/multimodal/face/enroll` | Enroll student face |
| POST | `/api/v1/multimodal/face/scan` | Recognize face + mark attendance |

### Default Credentials (DataInitializer seeds on startup)
| Role | Email | Password |
|---|---|---|
| ADMIN | `admin@eazyschool.com` | `admin123` |
| STUDENT | `student@eazyschool.com` | `student123` |

---

## Project Structure

```
SchoolPortal/
├── src/main/java/com/example/example1/
│   ├── api/                      # 15 REST API controllers
│   │   ├── AdminApiController.java
│   │   ├── CampusMonitorApiController.java
│   │   ├── CampusTwinApiController.java
│   │   ├── AnomalyDetectionApiController.java
│   │   ├── MultimodalApiController.java
│   │   ├── ExamApiController.java
│   │   ├── TimetableGeneratorApiController.java
│   │   ├── TutorApiController.java
│   │   └── ... (8 more)
│   ├── config/                   # Spring config (AI, Security, WS, Kafka)
│   ├── event/                    # Kafka producer + consumer + CampusEvent record
│   ├── model/                    # 26 JPA entities
│   ├── repository/               # 21 Spring Data repositories
│   └── service/                  # 15 AI + business services
│       ├── CampusMonitorService.java   (autonomous @Scheduled)
│       ├── CampusTwinService.java      (digital twin forecasting)
│       ├── AnomalyDetectionService.java
│       ├── MultimodalClassroomService.java
│       ├── FaceAttendanceService.java
│       ├── TutorService.java
│       ├── PerformancePredictionService.java
│       ├── ExamAiService.java
│       └── ... (7 more)
├── frontend/                     # React 19 + TypeScript + Vite
│   └── src/
│       ├── pages/                # 14 pages
│       │   ├── Dashboard.tsx     (stats + autonomous monitor panel)
│       │   ├── CampusTwin.tsx    (digital twin charts)
│       │   ├── AnomalyDashboard.tsx
│       │   ├── Tutor.tsx         (learn + quiz + study plan + from content)
│       │   └── ... (10 more)
│       └── components/
│           └── Chatbot/ChatPanel.tsx   (voice AI chatbot)
├── campus-ai-service/            # Python FastAPI microservice
│   ├── main.py                   # OCR + face recognition + Whisper STT
│   ├── requirements.txt
│   └── Dockerfile
├── k8s/                          # Kubernetes manifests
│   ├── namespace.yaml
│   ├── postgres-deployment.yaml
│   ├── kafka-deployment.yaml
│   ├── backend-deployment.yaml
│   ├── frontend-deployment.yaml
│   └── ingress.yaml
├── prometheus/prometheus.yml     # Prometheus scrape config
├── logstash/pipeline/            # Logstash JSON log pipeline
├── docker-compose.yml            # 7-service local stack
├── docker-compose.monitoring.yml # Prometheus + Grafana overlay
├── docker-compose.elk.yml        # ELK stack overlay
└── .github/workflows/ci.yml      # Build + Docker Hub push
```

---

## Prerequisites

### OpenAI API Key

This project uses the **OpenAI API** (`gpt-4o-mini` by default) for all AI features — tutor, predictions, exam generation, timetable, campus monitor, digital twin, anomaly detection, chatbot, and multimodal classroom.

**Step 1 — Get an API key**

1. Go to [platform.openai.com](https://platform.openai.com) and sign up / log in
2. Navigate to **API Keys** → click **Create new secret key**
3. Copy the key (starts with `sk-...`) — you won't see it again

**Step 2 — Fund your account** (required for API calls)

- Add a payment method under **Billing → Add payment method**
- `gpt-4o-mini` costs **~$0.15 per 1M input tokens** — a full development session typically costs a few cents
- Optionally cap your spend under **Billing → Usage limits**

**Step 3 — Set the environment variable**

```bash
# macOS / Linux
export OPENAI_API_KEY=sk-...

# Windows PowerShell
$env:OPENAI_API_KEY = "sk-..."

# Windows CMD
set OPENAI_API_KEY=sk-...
```

> **Tip:** Add the `export` line to your `~/.zshrc` or `~/.bashrc` so it persists across terminal sessions.

---

## Quick Start

### Path A — Local H2 (minimal setup — just Java + Node + an API key)

```bash
# 1. Set your OpenAI API key (see Prerequisites above)
export OPENAI_API_KEY=sk-...

# 2. Start backend (H2 in-memory, Kafka disabled gracefully — no extra services needed)
./mvnw spring-boot:run

# 3. Start frontend (new terminal)
cd frontend && npm install && npm run dev
```

Open http://localhost:5173 — login with `admin@eazyschool.com / admin123`.

> The DataInitializer seeds admin + student accounts and sample courses on first run automatically.

### Path B — Full Docker stack (6 services: postgres + kafka + campus-ai + backend + frontend)

**Step 1 — Create a `.env` file** in the project root:

```bash
# .env
OPENAI_API_KEY=sk-...
```

**Step 2 — Start all services:**

```bash
docker compose up -d
```

No model pulling required. The OpenAI API is called over HTTPS — no local GPU or Ollama installation needed.

**Step 3 (optional) — Add monitoring / logging overlays:**

```bash
# Prometheus + Grafana
docker compose -f docker-compose.yml -f docker-compose.monitoring.yml up -d

# ELK centralized logging
docker compose -f docker-compose.yml -f docker-compose.elk.yml up -d
```

| Service | URL |
|---|---|
| Frontend | http://localhost |
| Backend API | http://localhost:7000 |
| Swagger UI | http://localhost:7000/swagger-ui.html |
| Campus AI Service | http://localhost:8060/docs |
| Prometheus | http://localhost:9090 |
| Grafana | http://localhost:3000 (admin/admin) |
| Kibana | http://localhost:5601 |

---

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| **`OPENAI_API_KEY`** | *(required)* | Your OpenAI secret key — get it at platform.openai.com |
| `AI_MODEL` | `gpt-4o-mini` | OpenAI chat model (e.g. `gpt-4o`, `gpt-4o-mini`) |
| `DB_URL` | H2 in-memory | PostgreSQL JDBC URL in production |
| `DB_USER` / `DB_PASSWORD` | `sa` / empty | Database credentials |
| `JWT_SECRET` | base64 key | HMAC-SHA512 signing key |
| `JWT_EXPIRATION` | `86400000` | Token TTL in milliseconds (24h) |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka broker address (app starts without Kafka) |
| `CAMPUS_AI_SERVICE_URL` | `http://localhost:8060` | Python microservice URL (OCR, face, audio) |
| `MAIL_HOST` | `smtp.gmail.com` | SMTP server (optional) |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | empty | SMTP credentials |
| `DOCKER_USERNAME` / `DOCKER_PASSWORD` | — | GitHub Actions Docker Hub secrets |

> **GitHub Actions:** Add `OPENAI_API_KEY` as a repository secret under **Settings → Secrets and variables → Actions** so the CI build step can start the Spring Boot application context successfully.

---

## Why This Project

This platform demonstrates enterprise-grade AI application architecture at campus scale: OpenAI API integration via Spring AI's provider-agnostic `ChatClient` powering 8 distinct AI services; event-driven Kafka pipeline decoupling attendance, grade, and submission events; autonomous `@Scheduled` background jobs for daily campus monitoring and weekly anomaly detection; a Python FastAPI microservice handling computer-vision tasks (face recognition via `face_recognition`, OCR via Tesseract, audio transcription via Whisper) integrated via RestTemplate; real-time notifications via WebSocket STOMP; Spring Security 6 JWT RBAC with dual filter chains; and Kubernetes-ready deployment with Prometheus observability and ELK centralized logging. Every AI feature uses structured prompting with deterministic output parsing — no hallucination-prone free-form responses.
