# EduSmart — Adaptive Learning & Intelligent Education Platform

EduSmart is a learning platform that adapts to each student. Teachers structure courses into modules, lessons and
**learning objectives**; every quiz answer updates the student's mastery of each objective; a rule-based engine then
builds a personal **learning path** in which every recommendation explains *why* it is there. An LLM assistant drafts
quizzes from the teacher's own lessons — always as drafts a human must review and publish — and explains a student's
results from anonymous, aggregated scores.

| Layer | Technology |
|---|---|
| Frontend | React 19, TypeScript, Vite, Tailwind CSS 4, shadcn/ui pattern (Radix), TanStack Query, Recharts |
| Backend | Java 17, Spring Boot 3 (modular monolith), Spring Security (JWT + rotating refresh cookie), Spring Data JPA, Flyway |
| Database | PostgreSQL 16 |
| AI service | Python, FastAPI, Pydantic v2 — providers: deterministic mock (default, no key), Anthropic Claude, any OpenAI-compatible server (Ollama, vLLM…) |
| Delivery | Docker Compose (4 services, health checks, volumes) |
| Tests | JUnit 5, Mockito, Testcontainers · Pytest · Vitest + Testing Library |

## Quick start

```bash
cp .env.example .env          # then set POSTGRES_PASSWORD, JWT_SECRET, AI_INTERNAL_TOKEN
docker compose up -d --build
```

Open http://localhost:3010 — demo accounts (password `EduSmart2026`, created because `APP_SEED_DEMO=true`):

| Role | E-mail |
|---|---|
| Admin | `admin@edusmart.dev` |
| Teacher | `teacher@edusmart.dev` (owns the demo "Java Fundamentals" course), `teacher2@edusmart.dev` |
| Student | `student@edusmart.dev`, `student2@edusmart.dev` |

The seed creates accounts and content only — no fake progress or scores: dashboards fill up as you use the app.

## What each role can do

- **Student:** browse and enroll; read Markdown lessons (time on page is measured); take timed quizzes; see a per-objective diagnosis; follow an adaptive learning path; ask the AI coach to explain results; notifications.
- **Teacher:** create courses, modules, lessons, resources (PDF / links / video) and objectives with prerequisites; build quizzes (single choice, multiple select, true/false, short answer); generate quiz drafts with AI and regenerate single questions; grade short answers; class analytics.
- **Admin:** platform dashboard, users (create, disable — sessions revoked), all courses, categories, enrollments, platform settings.

## Repository layout

```
backend/            Spring Boot API (packages: auth, user, course, module, lesson, storage, enrollment, progress,
                    assessment, recommendation, analytics, ai, notification, security, config, common)
python-ai-service/  FastAPI AI service (providers, prompts, validators, tests)
frontend/           React app (pages per role, components/ui, hooks, lib/api.ts) + nginx.conf
docs/               EDUSMART_GUIDE.md (20 chapters) and the documentation set below
docker-compose.yml  full stack · .env.example documents every variable
```

## Documentation

| Document | Content |
|---|---|
| [`docs/EDUSMART_GUIDE.md`](docs/EDUSMART_GUIDE.md) | complete technical guide: concepts, architecture, database, security, React, engines, AI, Docker, tests, limitations, 95 interview questions |
| [`docs/API_DOCUMENTATION.md`](docs/API_DOCUMENTATION.md) | every endpoint, role, payload and error code |
| [`docs/DATABASE_DOCUMENTATION.md`](docs/DATABASE_DOCUMENTATION.md) | tables, relations, indexes, migrations |
| [`docs/DEPLOYMENT_GUIDE.md`](docs/DEPLOYMENT_GUIDE.md) | Docker, environment variables, LLM providers, local development, production checklist |
| [`docs/INTERVIEW_QUESTIONS.md`](docs/INTERVIEW_QUESTIONS.md) | the interview chapter as a standalone file |
| [`DEVELOPMENT_PROGRESS.md`](DEVELOPMENT_PROGRESS.md) | what is done and how it was verified |

The guide is assembled from `docs/guide-src/` with `python docs/build-guide.py` (it inlines the real SQL migrations).

## Development

See [`docs/DEPLOYMENT_GUIDE.md`](docs/DEPLOYMENT_GUIDE.md#5-local-development-without-docker-except-the-database). In short:
PostgreSQL on 5434, AI service on 8011, backend on 8081, Vite on 5176 (proxies `/api`).

```bash
cd backend && ./mvnw test                 # needs Docker for Testcontainers
cd python-ai-service && pytest -q
cd frontend && npm test
```

## Security highlights

Passwords hashed with BCrypt · short-lived JWT access token kept in memory · refresh token in an `HttpOnly; SameSite=Strict`
cookie, hashed server-side, rotated on use, with reuse detection · RBAC by URL space and method security, plus ownership
checks · another student's data answers 404 · quiz delivery never contains the answer key (asserted on raw JSON in tests) ·
grading only on the server · upload types checked by magic bytes · secrets only from environment variables · the AI
service is internal, token-protected, receives no student identity and can never publish anything.
