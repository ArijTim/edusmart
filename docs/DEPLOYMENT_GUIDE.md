# EduSmart — Deployment Guide

## 1. Prerequisites

| Tool | Version used | For |
|---|---|---|
| Docker Engine + Compose v2 | Docker 29, Compose 5 | the full stack (recommended path) |
| Java | 17 | backend development (`./mvnw` downloads Maven) |
| Node.js | 22 | frontend development |
| Python | 3.11+ (image uses 3.12) | AI service development |

## 2. Full stack with Docker Compose

```bash
cp .env.example .env
# edit .env: POSTGRES_PASSWORD, JWT_SECRET (≥ 32 random chars), AI_INTERNAL_TOKEN
#   e.g.  openssl rand -base64 48
docker compose up -d --build
docker compose ps            # wait until every service is "healthy"
```

Open **http://localhost:3010**. With `APP_SEED_DEMO=true`, demo accounts exist (password `EduSmart2026`):
`admin@edusmart.dev`, `teacher@edusmart.dev`, `teacher2@edusmart.dev`, `student@edusmart.dev`, `student2@edusmart.dev`.

`docker compose` refuses to start if `POSTGRES_PASSWORD`, `JWT_SECRET` or `AI_INTERNAL_TOKEN` is missing (`${VAR:?}` guards).

### Services

| Service | Image | Port | Health check | Notes |
|---|---|---|---|---|
| `postgres` | `postgres:16-alpine` | internal 5432 | `pg_isready` | volume `postgres-data` |
| `ai-service` | built from `python-ai-service/` | internal 8000 only | `GET /health` | never published on the host |
| `backend` | built from `backend/` (multi-stage, JRE, non-root) | `${BACKEND_PORT:-8081}` | `/actuator/health` | volume `uploads` (thumbnails, PDFs); Flyway migrates on start |
| `frontend` | built from `frontend/` (Vite build → nginx) | `${FRONTEND_PORT:-3010}` | `GET /` | serves the SPA and proxies `/api` to the backend |

Start order is enforced by health checks: postgres → ai-service → backend → frontend.

### Everyday commands

```bash
docker compose logs -f backend            # follow one service
docker compose up -d --build backend      # rebuild after a code change
docker compose down                       # stop, keep data
docker compose down -v                    # stop and DELETE database and uploads
```

## 3. Environment variables

| Variable | Default | Meaning |
|---|---|---|
| `POSTGRES_PASSWORD` | — (required) | database password (also passed to the backend) |
| `JWT_SECRET` | — (required) | HS256 key, ≥ 32 bytes; the backend refuses shorter keys |
| `AI_INTERNAL_TOKEN` | — (required) | shared secret backend ↔ AI service (`X-Internal-Token`) |
| `COOKIE_SECURE` | `false` | set `true` behind HTTPS so the refresh cookie is `Secure` |
| `PUBLIC_URL` | `http://localhost:3010` | allowed CORS origin (only needed for cross-origin clients; the web app is same-origin) |
| `AI_PROVIDER` | `mock` | `mock` · `anthropic` · `openai_compatible` |
| `AI_MODEL` | provider default | e.g. `claude-opus-5-5`, `llama3.1` |
| `ANTHROPIC_API_KEY` | empty | required for `anthropic` |
| `ANTHROPIC_FALLBACKS` | `default` | server-side refusal fallback for Claude; empty to disable |
| `OPENAI_BASE_URL` / `OPENAI_API_KEY` | Ollama on the host | for `openai_compatible` |
| `APP_SEED_DEMO` | `true` | create demo accounts and course on an empty database — **set `false` in production** |
| `API_DOCS_ENABLED` | `false` | Swagger UI on the backend port |
| `FRONTEND_PORT` / `BACKEND_PORT` | `3010` / `8081` | host ports |

Backend-only variables (defaults in `application.yml`): `JWT_ACCESS_TTL_MINUTES` (15), `JWT_REFRESH_TTL_DAYS` (7),
`AI_TIMEOUT_SECONDS` (90), `AI_GENERATIONS_PER_HOUR` (20), `AI_MAX_CONTEXT_CHARS` (12000), `REMINDER_CRON` (`0 0 8 * * *`).
AI-service variables: `AI_MAX_RETRIES` (2), `AI_REQUEST_TIMEOUT_SECONDS` (60), `AI_MAX_OUTPUT_TOKENS` (16000).

Secrets live only in `.env` (git-ignored) or in your platform's secret store. Nothing secret is baked into an image.

## 4. Switching the LLM provider

- **No key (default):** `AI_PROVIDER=mock` — deterministic, offline, used by all tests. Good for demos of the workflow; question quality is basic.
- **Claude:** `AI_PROVIDER=anthropic`, `ANTHROPIC_API_KEY=…` (optionally `AI_MODEL`), then `docker compose up -d ai-service`.
- **Local model:** run Ollama on the host (`ollama pull llama3.1`), then `AI_PROVIDER=openai_compatible`,
  `OPENAI_BASE_URL=http://host.docker.internal:11434/v1`, `AI_MODEL=llama3.1`. On Linux add
  `extra_hosts: ["host.docker.internal:host-gateway"]` to the `ai-service` service.

Whatever the provider, generated quizzes are validated twice and saved as **drafts** a teacher must publish.

## 5. Local development without Docker (except the database)

```bash
# database
docker run -d --name edusmart-dev-db -e POSTGRES_DB=edusmart -e POSTGRES_USER=edusmart \
  -e POSTGRES_PASSWORD=edusmart_dev -p 5434:5432 postgres:16-alpine

# AI service (port 8011)
cd python-ai-service && python -m venv .venv && .venv/Scripts/pip install -r requirements-dev.txt   # Windows path; bin/ on Linux/macOS
.venv/Scripts/python -m uvicorn app.main:app --port 8011

# backend (port 8081, uses localhost:5434 and localhost:8011 by default)
cd backend && ./mvnw spring-boot:run

# frontend (port 5176, proxies /api to localhost:8081)
cd frontend && npm install && npm run dev
```

## 6. Tests

```bash
cd backend && ./mvnw test            # unit + Testcontainers integration tests (Docker must be running)
cd python-ai-service && .venv/Scripts/python -m pytest -q
cd frontend && npm test && npm run typecheck && npm run build
```

## 7. Production checklist

- [ ] HTTPS in front of the `frontend` service (reverse proxy or load balancer) and `COOKIE_SECURE=true`
- [ ] strong unique `JWT_SECRET`, `POSTGRES_PASSWORD`, `AI_INTERNAL_TOKEN`; rotate `JWT_SECRET` to log everyone out
- [ ] `APP_SEED_DEMO=false`, `API_DOCS_ENABLED=false`; do not publish `BACKEND_PORT` (remove the `ports` mapping)
- [ ] backups of the `postgres-data` and `uploads` volumes (`pg_dump`, volume snapshots)
- [ ] log collection for the four services; alerting on health checks
- [ ] review the Content-Security-Policy in `frontend/nginx.conf` (it allows one inline script used for the theme)
