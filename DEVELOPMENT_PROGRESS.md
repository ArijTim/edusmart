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
- Verification: migration applied cleanly on `postgres:16-alpine` (28 tables). Guide reconciled with the implementation in Phase 13.

## Phase 2 — Architecture & database
- [x] Architecture (guide ch. 4), schema (ch. 5), API contracts (ch. 4.7, 9–15)
- [x] Project structure: `backend/`, `python-ai-service/`, `frontend/`, `docs/`
- [x] Migration `V2__refresh_token_rotation_flag.sql` (added after an integration test exposed a logout bug)

## Phase 3 — Frontend design
- [x] Vite + React 19 + TS + Tailwind 4 tokens (spec palette, light default, dark mode), Fraunces / Figtree / JetBrains Mono
- [x] Layout with role navigation (ledger sidebar, mobile drawer, notification bell), shadcn-style UI kit on Radix
- Verification: `tsc -b` clean, production build OK, checked in the browser at desktop size in light and dark mode.

## Phase 4 — Backend foundation
- [x] Spring Boot 3.5 / Java 17, PostgreSQL + Flyway (`ddl-auto: validate`), entities & repositories
- [x] Auth: register / login / refresh (rotation, reuse detection, 30 s multi-tab grace for rotated tokens) / logout / me; BCrypt
- [x] Password change and account deactivation revoke every refresh token (found during frontend work, fixed + 2 ITs)
- [x] Security: stateless JWT filter, RBAC by URL space + `@PreAuthorize`, `OwnershipGuard`, uniform JSON errors; Spring's default in-memory user excluded
- Verification: `AuthControllerIT` (7), `JwtServiceTest`, `SecurityIT` pass.

## Phase 5 — Course management
- [x] Categories, courses, prerequisites, publication rules (needs a lesson), archive, draft-only delete, thumbnails (magic bytes, 2 MB)
- [x] Modules, lessons (Markdown), ordering, resources (PDF ≤ 20 MB / link / video), objectives with prerequisite cycle detection
- [x] Frontend: catalog with filters, course detail, teacher course editor (content, objectives, quizzes, students, details)
- Verification: `CourseControllerIT` (6); editor screens exercised manually in the browser.

## Phase 6 — Enrollment & progress
- [x] Enrollment / drop / re-enroll, lesson access control, idempotent completion, time heartbeat, course completion + notification
- [x] Frontend: My Learning, course learning page, lesson viewer (safe Markdown, PDF download, 30 s visible-page heartbeat)
- Verification: manual browser run as `student@edusmart.dev` against the real API.

## Phase 7 — Assessment engine
- [x] Quiz/question CRUD with `QuestionValidator`, publication, lock after the first attempt
- [x] Attempts (start or resume, limits, timer with 30 s tolerance, `late` flag), server-side grading, short-answer manual review
- [x] Results & history; the delivery JSON never contains the answer key (asserted on the raw response)
- [x] Frontend: quiz intro, player (countdown, auto-submit once, session draft), results with per-objective diagnosis, grading screen
- Verification: `GradingServiceTest`, `QuestionValidatorTest`, `AttemptControllerIT` (4); browser run: quiz taken, graded, result shown.

## Phase 8 — Adaptive learning
- [x] EMA skill model, 5 recommendation rules with documented scoring and priorities, learning paths with reasons
- [x] Frontend: learning path (complete / dismiss / refresh), progress page
- Verification: `SkillModelTest`, `RecommendationEngineTest`; browser: recommendations recomputed after a quiz.

## Phase 9 — LLM assistant
- [x] FastAPI service: providers mock (default, deterministic) / anthropic (`claude-opus-5-5`, effort medium, server-side fallbacks) / openai_compatible; prompts, JSON extraction, rule validation, retries with feedback, timeouts, internal token
- [x] Spring integration: rate limit, re-validation, quiz always DRAFT + `source = AI`, failures recorded, question regeneration, anonymous performance explanation
- [x] Frontend: AI generator, review banner, regenerate button, AI coach on the learning path
- Verification: 41 pytest tests, `AiQuizServiceIT` (3); browser: generation → draft quiz with the mock provider.
- Not verified: a real Claude or Ollama call (no API key in this environment).

## Phase 10 — Analytics & notifications
- [x] Student / teacher / admin dashboards computed from stored data (no simulated figures)
- [x] Notifications (types, read / read-all, unread count polled), daily inactivity reminders (scheduled)
- Verification: dashboards checked in the browser for the three roles; the reminder job is not covered by a test.

## Phase 11 — Integration & testing
- [x] Backend: 66 tests (unit + Testcontainers ITs), 0 failure
- [x] AI service: 41 pytest tests, 0 failure
- [x] Frontend: 11 Vitest tests, `tsc -b` clean, production build OK

## Phase 12 — Docker
- [x] Multi-stage Dockerfiles (non-root backend), nginx SPA + `/api` proxy + security headers, compose with health checks, volumes, required secrets
- [x] `.env.example` documents every variable; `.env` is git-ignored
- Verification: `docker compose up -d --build` → 4 services healthy; through nginx on :3010: login, refresh, logout then refresh → 401, AI generation (mock) → 201 draft quiz; Spring's generated password no longer logged; browser login and catalog with the CSP active. The audit found that nginx dropped the security headers (location-level `add_header`) and that the CSP blocked inlined fonts: both fixed (`frontend/security-headers.conf`).

## Phase 13 — Documentation
- [x] README, `docs/API_DOCUMENTATION.md`, `docs/DATABASE_DOCUMENTATION.md`, `docs/DEPLOYMENT_GUIDE.md`, `docs/INTERVIEW_QUESTIONS.md` (generated from chapter 20)
- [x] Guide reconciled with the code (temperatures vs Claude, ports, hooks, real test list, V2 migration, session revocation)

## Phase 14 — Final audit
- [x] Spec checklist reviewed; UI texts that contradicted server rules corrected; locked quizzes hide edit controls
- Known limits (see guide ch. 19): no e-mail, no MFA, mock-only AI verification, reminder job untested, large JS chunks (~490 kB) not split further.
