# EduSmart — Development Progress

Rule: an item is ticked `[x]` only once it builds and its tests or a real run actually pass.
`[~]` = started, not verified. Each phase ends with a verification note.

## Environment decisions
- Root: `C:\dev\edusmart` (the `C:\dev` workspace holds other, unrelated projects).
- Toolchain: Java 17, Maven wrapper, Node 22, Docker 29 + Compose, Python 3.11 for the local venv (images use `python:3.12-slim`).
- Ports (chosen to avoid the other projects): dev PostgreSQL `5434` (container `edusmart-dev-db`), backend `8081`, AI service `8011`, Vite `5176`; Docker Compose frontend `3010`, backend `8081`.

## Phase 1 — Repository inspection & technical guide
- [x] Inspect working directory and toolchain
- [x] `docs/EDUSMART_GUIDE.md` — 20 chapters, diagrams (Mermaid), interview chapter last (built by `docs/build-guide.py` from `docs/guide-src/`)
- [x] Chapter 5 SQL = real migration `V1__init.sql`, validated on PostgreSQL 16
- [x] This progress file
- Verification: migration applied cleanly on `postgres:16-alpine` (28 tables). Guide claims to be reconciled with the implementation in Phase 13.

## Phase 2 — Architecture & database
- [x] Architecture (guide ch. 4), schema (ch. 5), API contracts (ch. 4.7, 9–15)
- [ ] Project structure initialised (backend, python-ai-service, frontend)

## Phase 3 — Frontend design
- [ ] Vite + React 19 + TS + Tailwind 4, design tokens
- [ ] Layouts, role navigation, reusable UI components

## Phase 4 — Backend foundation
- [ ] Spring Boot project, PostgreSQL + Flyway, entities & repositories
- [ ] Authentication (register/login/refresh/logout/me), JWT, BCrypt
- [ ] Spring Security config, RBAC, ownership guard

## Phase 5 — Course management
- [ ] Categories, courses, prerequisites, publication rules, thumbnails
- [ ] Modules, lessons, resources (PDF/link/video), objectives
- [ ] Frontend: catalog, course detail, teacher course editor

## Phase 6 — Enrollment & progress
- [ ] Enrollment, lesson access, completion, time tracking, course completion
- [ ] Frontend: My Learning, lesson viewer

## Phase 7 — Assessment engine
- [ ] Quiz/question CRUD + validation, publication
- [ ] Attempts (start/resume/limits/timer), server-side grading, manual review
- [ ] Results & history; answer key never exposed (JSON test)

## Phase 8 — Adaptive learning
- [ ] Skill model, recommendation rules & scoring, learning paths

## Phase 9 — LLM assistant
- [ ] FastAPI service, providers (mock / anthropic / openai_compatible), prompts, validation, retries
- [ ] Spring integration, DRAFT enforcement, regenerate question, performance explanation

## Phase 10 — Analytics & notifications
- [ ] Student / teacher / admin dashboards from real data
- [ ] Notifications, read/unread, reminders

## Phase 11 — Integration & testing
- [ ] Backend tests · [ ] AI service tests · [ ] Frontend tests

## Phase 12 — Docker
- [ ] Dockerfiles, docker-compose, health checks, `.env.example`, full stack started

## Phase 13 — Documentation
- [ ] README, API_DOCUMENTATION, DATABASE_DOCUMENTATION, DEPLOYMENT_GUIDE, INTERVIEW_QUESTIONS
- [ ] Guide reconciled with the actual implementation

## Phase 14 — Final audit
- [ ] Checklist of the specification verified end to end
