# EduSmart — REST API Documentation

Base URL: `/api` (same origin as the web app: proxied by Vite in development and by nginx in Docker).
Live, always up-to-date schema: Swagger UI at `http://localhost:8081/swagger-ui.html` and OpenAPI JSON at `/v3/api-docs`
when `API_DOCS_ENABLED=true` (default in development, `false` in Docker).

## Conventions

| Topic | Rule |
|---|---|
| Format | JSON, UTF-8. Dates are ISO-8601 UTC strings. |
| Null fields | **omitted** from responses (`non_absent`). A missing optional field means "no value". |
| Authentication | `Authorization: Bearer <accessToken>` (JWT, 15 min). The refresh token is an `HttpOnly; SameSite=Strict; Path=/api/auth` cookie named `edusmart_refresh`. |
| Pagination | `?page=0&size=20` → `{ "content": [...], "page", "size", "totalElements", "totalPages" }`. |
| Errors | `{ "status", "error", "message", "path", "timestamp", "fieldErrors"?: { "field": "message" } }` |
| Status codes | 400 validation / business rule · 401 not authenticated · 403 wrong role or not owner/enrolled · 404 not found **or not yours** (other students' data is reported as missing, never as forbidden) · 409 conflict · 429 AI rate limit · 502 AI service failure |

Roles: `STUDENT`, `TEACHER`, `ADMIN`. URL spaces are protected first by path (`/api/admin/**` → ADMIN, `/api/teacher/**` → TEACHER or ADMIN),
then by `@PreAuthorize` on student endpoints and by an ownership check (a teacher only manages their own courses; an admin manages all).

---

## 1. Authentication — `/api/auth`

| Method | Path | Access | Body → Response |
|---|---|---|---|
| POST | `/auth/register` | public | `{email, password, firstName, lastName}` → 201 `{accessToken, expiresIn, user}` + refresh cookie. Always creates a STUDENT. Password: ≥ 8 chars with a letter and a digit. 409 if the e-mail exists (case-insensitive). 403 if registration is disabled in settings. |
| POST | `/auth/login` | public | `{email, password}` → 200 same as register. 401 "Invalid email or password" (also for disabled accounts). |
| POST | `/auth/refresh` | refresh cookie | → 200 `{accessToken, expiresIn, user}` + **rotated** cookie. 401 if missing, expired or revoked. Reuse of a revoked token (outside the 30 s multi-tab grace for rotated tokens) revokes every session of the user. |
| POST | `/auth/logout` | refresh cookie | → 204, revokes the token and clears the cookie. |
| GET | `/auth/me` | authenticated | → `User` |

## 2. Users, profile and settings

| Method | Path | Access | Notes |
|---|---|---|---|
| GET | `/users/me` | authenticated | `Profile {user, bio, educationLevel, learningGoal, expertise, website}` |
| PUT | `/users/me` | authenticated | `{firstName, lastName, bio?, educationLevel?, learningGoal?, expertise?, website?}` |
| PUT | `/users/me/password` | authenticated | `{currentPassword, newPassword}` → 204. 400 if the current password is wrong. **Revokes every refresh token** of the user. |
| GET | `/admin/users?role=&q=&page=&size=` | ADMIN | paged `User` list (never contains password hashes) |
| POST | `/admin/users` | ADMIN | `{email, password, firstName, lastName, role}` → 201 |
| PATCH | `/admin/users/{id}/status` | ADMIN | `{enabled}`. Disabling revokes the user's refresh tokens. An admin cannot disable themself. |
| GET | `/settings/public` | public | `{platformName, registrationEnabled}` |
| GET | `/admin/settings` | ADMIN | `[{key, value, description}]` |
| PUT | `/admin/settings/{key}` | ADMIN | `{value}`; validated per key (`platform.name`, `registration.enabled`, `quiz.default-max-attempts` 1–20, `reminder.inactivity-days` 1–365); unknown keys → 400 |

## 3. Catalog, courses and categories

| Method | Path | Access | Notes |
|---|---|---|---|
| GET | `/courses?q=&categoryId=&difficulty=&sort=newest\|popular\|title&page=&size=` | public | published courses only → paged `CourseCard` |
| GET | `/courses/{id}` | public (drafts: owner/admin only) | `CourseDetail {card, description, language, prerequisites, modules (outline), objectives, viewerEnrollment?, viewerIsOwner}` |
| GET | `/categories` | public | `Category[]` |
| GET | `/teacher/courses?page=&size=` | TEACHER/ADMIN | own courses (all statuses) |
| POST | `/teacher/courses` | TEACHER/ADMIN | `CourseRequest {title, summary, description?, categoryId?, difficulty, language?, prerequisiteIds?}` → 201 DRAFT |
| PUT | `/teacher/courses/{id}` | owner/admin | same body |
| DELETE | `/teacher/courses/{id}` | owner/admin | only DRAFT courses (409 otherwise: archive instead) |
| POST | `/teacher/courses/{id}/publish` | owner/admin | 400 without at least one lesson |
| POST | `/teacher/courses/{id}/archive` | owner/admin | only published courses; removed from catalog, results kept |
| POST | `/teacher/courses/{id}/thumbnail` | owner/admin | multipart `file` (PNG/JPEG/WebP, ≤ 2 MB, type checked from content) |
| GET | `/files/thumbnails/{name}` | public | serves stored thumbnails |
| GET | `/admin/courses?status=&page=&size=` | ADMIN | every course |
| POST / PUT / DELETE | `/admin/categories[/{id}]` | ADMIN | `{name, description?}`; names unique; deleting a category leaves its courses uncategorised |

## 4. Content: modules, lessons, objectives, resources

| Method | Path | Access | Notes |
|---|---|---|---|
| GET | `/teacher/courses/{courseId}/content` | owner/admin | full editor tree `CourseContent {modules[lessons[objectives, resources]], objectives}` |
| POST | `/teacher/courses/{courseId}/modules` | owner/admin | `{title, description?}` |
| PUT / DELETE | `/teacher/modules/{id}` | owner/admin | |
| PUT | `/teacher/courses/{courseId}/modules/order` | owner/admin | `{orderedIds: [...]}` (must list every module) |
| POST | `/teacher/modules/{moduleId}/lessons` | owner/admin | `{title, content? (Markdown), videoUrl?, estimatedMinutes, objectiveIds?}` |
| PUT / DELETE | `/teacher/lessons/{id}` | owner/admin | |
| PUT | `/teacher/modules/{moduleId}/lessons/order` | owner/admin | `{orderedIds}` |
| POST | `/teacher/lessons/{id}/resources` | owner/admin | JSON `{type: LINK\|VIDEO, title, url}` **or** multipart `title` + `file` (PDF ≤ 20 MB, magic bytes checked) |
| DELETE | `/teacher/resources/{id}` | owner/admin | |
| GET / POST | `/teacher/courses/{courseId}/objectives` | owner/admin | `{code, title, description?, prerequisiteIds?}`; codes unique per course; prerequisite cycles → 400 |
| PUT / DELETE | `/teacher/objectives/{id}` | owner/admin | |
| GET | `/lessons/{id}` | enrolled student, owner, admin | `LessonView` with `completed`, `timeSpentSeconds`, previous/next lesson ids |
| GET | `/resources/{id}/download` | enrolled student, owner, admin | PDF stream (`Content-Disposition: attachment`) |

## 5. Enrollment and progress

| Method | Path | Access | Notes |
|---|---|---|---|
| POST | `/courses/{courseId}/enroll` | STUDENT | published courses only; 409 if already active; re-activates a dropped enrollment |
| DELETE | `/courses/{courseId}/enroll` | STUDENT | status → DROPPED (history kept) |
| GET | `/me/enrollments` | STUDENT | `Enrollment[]` with `progressPercent`, `nextLesson` |
| POST | `/lessons/{lessonId}/complete` | STUDENT, enrolled | idempotent → `CourseProgress`; 100 % → enrollment COMPLETED + notification |
| POST | `/lessons/{lessonId}/time` | STUDENT, enrolled | `{seconds}` (0–3600; the web app sends 30 every 30 s while the page is visible) |
| GET | `/me/courses/{courseId}/progress` | STUDENT | `CourseProgress {progressPercent, completedLessonIds, …}` |
| GET | `/teacher/courses/{courseId}/students` | owner/admin | `EnrollmentAdmin[]` |
| GET | `/admin/enrollments?courseId=&status=&page=&size=` | ADMIN | paged |

## 6. Assessment

### Teacher side
| Method | Path | Notes |
|---|---|---|
| GET / POST | `/teacher/courses/{courseId}/quizzes` | `QuizRequest {title, description?, moduleId?, lessonId?, kind, difficulty, durationMinutes?, passingScore, maxAttempts, shuffleQuestions, showAnswersAfterSubmit}` → `QuizEditor` (with answer key) |
| GET / PUT / DELETE | `/teacher/quizzes/{id}` | once a student has attempted the quiz, settings, questions and deletion are locked (409: archive and create a new version) |
| POST | `/teacher/quizzes/{id}/publish` · `/archive` | publish needs ≥ 1 question; notifies enrolled students |
| POST | `/teacher/quizzes/{id}/questions` | `QuestionRequest {type, statement, explanation?, difficulty, points, objectiveId?, options: [{text, correct}]}` (for SHORT_ANSWER the options are the accepted answers) |
| PUT / DELETE | `/teacher/questions/{id}` | |
| GET | `/teacher/quizzes/{id}/attempts` | `AttemptListItem[]` |
| GET | `/teacher/attempts/{id}` | full `AttemptResult` with the answer key |
| GET | `/teacher/grading/pending` | short answers awaiting review |
| POST | `/teacher/grading/answers/{answerId}` | `{awardedPoints, feedback?}` → recomputed `AttemptResult`; when no answer is pending the attempt becomes GRADED and the skill model is updated |

### Student side
| Method | Path | Notes |
|---|---|---|
| GET | `/courses/{courseId}/quizzes` | published quizzes with `attemptsUsed`, `bestScore`, `inProgressAttemptId` |
| GET | `/quizzes/{id}` | quiz summary + own attempts |
| POST | `/quizzes/{id}/attempts` | starts **or resumes** the open attempt → `AttemptStart {attemptId, expiresAt?, quiz: QuizDelivery}`. **The delivery payload never contains `correct`, `explanation` or accepted answers.** 409 when attempts are exhausted. |
| POST | `/attempts/{id}/submit` | `{answers: [{questionId, selectedOptionIds?} \| {questionId, textAnswer?}]}` → `AttemptResult`. Graded on the server only; option ids from another question are ignored; 409 on a second submit; submissions after `expiresAt + 30 s` are graded and flagged `late`. |
| GET | `/attempts/{id}` | own attempt only (others → 404). Answer key included only if the quiz has `showAnswersAfterSubmit`. |
| GET | `/me/attempts?page=&size=` | history |

## 7. Adaptive learning — `/api/me` (STUDENT)

| Method | Path | Notes |
|---|---|---|
| GET | `/me/learning-paths` | one path per active enrollment |
| GET | `/me/courses/{courseId}/learning-path` | `LearningPath {summary, generatedAt, items: Recommendation[]}` |
| POST | `/me/courses/{courseId}/learning-path/refresh` | recompute now |
| GET | `/me/recommendations?limit=` | pending recommendations across courses, best first |
| PATCH | `/me/recommendations/{id}` | `{status: COMPLETED \| DISMISSED}` |

`Recommendation {type, title, reason, objectiveCode?, lessonId?, quizId?, score 0–100, priority HIGH|MEDIUM|LOW, rank}` — `reason` always explains the decision in plain words.

## 8. Analytics

| Method | Path | Access | Content |
|---|---|---|---|
| GET | `/me/analytics` | STUDENT | own KPIs, score trend, knowledge gaps, skill levels, per-course completion |
| GET | `/teacher/analytics?courseId=` | TEACHER/ADMIN | own courses: students, completion, average score, score distribution, hardest objectives, per-course overview, pending reviews |
| GET | `/admin/analytics` | ADMIN | platform counts, enrollments per month (6 months), attempts per day (30 days), top courses |

All figures are computed from stored enrollments, progress and graded attempts — nothing is simulated.

## 9. AI assistant

| Method | Path | Access | Notes |
|---|---|---|---|
| POST | `/teacher/ai/quiz-generations` | owner/admin | `{courseId, moduleId?, lessonId?, topic, difficulty, questionCount 1–20, questionTypes[], title?}` → 201 `{generation, quizId, questionsCreated, questionsRejected}`. The quiz is **always DRAFT with `source = AI`**. 429 above `AI_GENERATIONS_PER_HOUR` (default 20) per teacher; 502 when the AI service fails (generation recorded as FAILED). |
| GET | `/teacher/ai/quiz-generations` | TEACHER/ADMIN | own generation history |
| POST | `/teacher/questions/{id}/regenerate` | owner/admin | optional `{type}`; only for questions of a DRAFT quiz |
| GET | `/me/ai/performance-explanation?courseId=` | STUDENT, enrolled | `{summary, strengths[], focusAreas[], studyTips[], generatedBy}` — the AI receives only aggregated scores and objective titles, never the student's identity |

## 10. Notifications — `/api/notifications` (authenticated)

| Method | Path | Notes |
|---|---|---|
| GET | `/notifications?unreadOnly=&page=&size=` | own notifications, newest first |
| GET | `/notifications/unread-count` | `{count}` (polled every 30 s by the web app) |
| PATCH | `/notifications/{id}/read` | |
| POST | `/notifications/read-all` | `{updated}` |

Types: `ENROLLMENT`, `NEW_ASSESSMENT`, `QUIZ_RESULT`, `RECOMMENDATION`, `TEACHER_ACTIVITY`, `REMINDER`, `SYSTEM`.

## 11. Internal AI service (not exposed publicly)

FastAPI on port 8000 inside the Docker network; every `/api/ai/*` call needs header `X-Internal-Token: $AI_INTERNAL_TOKEN`.

| Method | Path | Response |
|---|---|---|
| GET | `/health` | `{status, provider, model}` (no token, no secret) |
| POST | `/api/ai/generate-quiz` | `{quiz, provider, model, attempts}` · 422 `invalid_llm_output` · 504 `llm_timeout` · 502 `llm_error` · 401 `unauthorized` |
| POST | `/api/ai/validate-quiz` | `{valid, errors[]}` |
| POST | `/api/ai/explain-performance` | `{explanation, provider, model, attempts}` |

## Example session (curl)

```bash
# login (stores the refresh cookie in cookies.txt)
curl -s -c cookies.txt -H 'Content-Type: application/json' \
  -d '{"email":"student@edusmart.dev","password":"EduSmart2026"}' http://localhost:8081/api/auth/login
TOKEN=...   # accessToken from the response
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/me/enrollments
curl -s -b cookies.txt -c cookies.txt -X POST http://localhost:8081/api/auth/refresh   # new access token
```
