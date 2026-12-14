# EduSmart — Database Documentation

PostgreSQL 16. The schema is owned by **Flyway** (`backend/src/main/resources/db/migration`) and checked at startup by
Hibernate (`ddl-auto: validate`): the application refuses to start if entities and tables disagree.

| Migration | Content |
|---|---|
| `V1__init.sql` | the 28 tables, constraints and indexes below, plus the reference rows (roles, platform settings) |
| `V2__refresh_token_rotation_flag.sql` | `refresh_tokens.rotated BOOLEAN NOT NULL DEFAULT FALSE` — distinguishes a token revoked by rotation (eligible for the 30 s multi-tab grace) from one revoked by logout, password change or account deactivation |

Rules: never edit an applied migration; add `V3__….sql` instead. Demo data (accounts, one Java course, two quizzes) is **not** in
migrations: it is created by `config/DemoDataSeeder` when `APP_SEED_DEMO=true`, and it creates no student activity.

## 1. Entity–relationship overview

```mermaid
erDiagram
  roles ||--o{ users : has
  users ||--o| student_profiles : "1-1"
  users ||--o| teacher_profiles : "1-1"
  users ||--o{ refresh_tokens : owns
  users ||--o{ courses : teaches
  course_categories ||--o{ courses : groups
  courses ||--o{ course_prerequisites : requires
  courses ||--o{ modules : contains
  modules ||--o{ lessons : contains
  lessons ||--o{ learning_resources : has
  courses ||--o{ learning_objectives : defines
  learning_objectives }o--o{ lessons : "lesson_objectives"
  learning_objectives ||--o{ objective_prerequisites : requires
  users ||--o{ enrollments : enrolls
  courses ||--o{ enrollments : has
  users ||--o{ lesson_progress : tracks
  lessons ||--o{ lesson_progress : tracked
  courses ||--o{ quizzes : has
  quizzes ||--o{ questions : contains
  learning_objectives ||--o{ questions : assesses
  questions ||--o{ answer_options : offers
  quizzes ||--o{ quiz_attempts : taken
  users ||--o{ quiz_attempts : takes
  quiz_attempts ||--o{ student_answers : records
  student_answers }o--o{ answer_options : "student_answer_selections"
  users ||--o{ student_skills : mastery
  learning_objectives ||--o{ student_skills : measured
  users ||--o{ learning_paths : follows
  learning_paths ||--o{ recommendations : lists
  users ||--o{ ai_quiz_generations : requests
  users ||--o{ notifications : receives
```

## 2. Tables

### Identity & security
| Table | Key columns | Notes |
|---|---|---|
| `roles` | `id`, `name` (ADMIN / TEACHER / STUDENT) | reference data |
| `users` | `email` (unique on `lower(email)`), `password_hash` (BCrypt), `role_id`, `enabled`, `last_login_at` | one role per user |
| `student_profiles` | PK = `user_id`; `bio`, `education_level`, `learning_goal` | |
| `teacher_profiles` | PK = `user_id`; `bio`, `expertise`, `website` | |
| `refresh_tokens` | `token_hash` (SHA-256, unique), `expires_at`, `revoked_at`, `rotated` (V2) | raw tokens are never stored |
| `platform_settings` | PK `setting_key`; `setting_value`, `description` | editable by admins, validated per key |

### Content
| Table | Key columns | Notes |
|---|---|---|
| `course_categories` | `name`, `slug` (unique) | `ON DELETE SET NULL` from courses |
| `courses` | `teacher_id`, `category_id`, `title`, `difficulty`, `status` (DRAFT/PUBLISHED/ARCHIVED), `thumbnail_path`, `published_at` | |
| `course_prerequisites` | (`course_id`, `prerequisite_id`) | self-reference forbidden by CHECK |
| `modules` | `course_id`, `position` | ordered |
| `lessons` | `module_id`, `content` (Markdown), `video_url`, `estimated_minutes`, `position` | |
| `learning_resources` | `lesson_id`, `type` (PDF/LINK/VIDEO), `url` **or** `file_path` + `file_size` | CHECK: PDF ⇒ file, others ⇒ url |
| `learning_objectives` | `course_id`, `code` (unique per course), `title` | unit of the adaptive engine |
| `lesson_objectives` | (`lesson_id`, `objective_id`) | which lessons teach which objective |
| `objective_prerequisites` | (`objective_id`, `prerequisite_id`) | cycles rejected by the service |

### Learning activity
| Table | Key columns | Notes |
|---|---|---|
| `enrollments` | unique (`student_id`, `course_id`); `status` ACTIVE/COMPLETED/DROPPED; `progress_percent`; `last_activity_at`; `last_reminder_at` | dropping keeps history |
| `lesson_progress` | unique (`student_id`, `lesson_id`); `completed`, `time_spent_seconds` | progress % = completed lessons / lessons of the course |

### Assessment
| Table | Key columns | Notes |
|---|---|---|
| `quizzes` | `course_id`, optional `module_id`/`lesson_id`, `kind` FORMATIVE/SUMMATIVE, `status`, `source` MANUAL/AI, `duration_minutes`, `passing_score`, `max_attempts`, `show_answers_after_submit` | AI quizzes are created DRAFT |
| `questions` | `quiz_id`, `learning_objective_id`, `type`, `statement`, `explanation`, `points`, `position` | |
| `answer_options` | `question_id`, `text`, `correct` | for SHORT_ANSWER: the accepted answers |
| `quiz_attempts` | `attempt_number`, `status` IN_PROGRESS/PENDING_REVIEW/GRADED, `expires_at`, `late`, `earned_points`, `max_points`, `score_percent`, `passed` | partial unique index: at most **one IN_PROGRESS attempt** per (quiz, student) |
| `student_answers` | `attempt_id`, `question_id`, `text_answer`, `grading_status`, `awarded_points`, `feedback`, `graded_by` | |
| `student_answer_selections` | (`student_answer_id`, `answer_option_id`) | chosen options |

### Adaptive learning, AI and notifications
| Table | Key columns | Notes |
|---|---|---|
| `student_skills` | unique (`student_id`, `objective_id`); `mastery` 0–1, `level` WEAK/DEVELOPING/PROFICIENT, `evidence_count`, `last_score` | EMA `0.4·old + 0.6·evidence` |
| `learning_paths` | unique (`student_id`, `course_id`); `summary`, `generated_at` | |
| `recommendations` | `type`, `title`, `reason`, `score` 0–100, `priority`, `status` PENDING/COMPLETED/DISMISSED/SUPERSEDED, `rank`, optional `objective_id`/`lesson_id`/`quiz_id` | |
| `ai_quiz_generations` | `teacher_id`, `course_id`, `topic`, `status` PENDING/SUCCEEDED/FAILED, `provider`, `model`, `error_message`, `quiz_id`, `duration_ms` | audit trail + rate limit source |
| `notifications` | `user_id`, `type`, `title`, `message`, `link`, `read_at` | unread = `read_at IS NULL` |

## 3. Indexes

| Index | Purpose |
|---|---|
| `ux_users_email_lower` | case-insensitive unique e-mail, login lookup |
| `ix_courses_catalog (status, category_id, difficulty)` | catalog filters |
| `ix_modules_course`, `ix_lessons_module` (with `position`) | ordered outlines |
| `ix_enrollments_course (course_id, status)` | teacher student lists, analytics |
| `ix_attempts_student (student_id, submitted_at DESC)` | history, score trend |
| `ux_attempts_one_in_progress` (partial, `WHERE status='IN_PROGRESS'`) | race-free "resume or start" |
| `ix_student_answers_pending` (partial) | grading queue |
| `ix_questions_objective`, `ix_student_skills_objective` | objective analytics |
| `ix_recommendations_student (student_id, course_id, status)` | learning path reads |
| `ix_ai_generations_teacher (teacher_id, created_at DESC)` | history and hourly rate limit |
| `ix_notifications_user`, `ix_notifications_unread` (partial) | inbox and unread badge |

## 4. Integrity rules enforced by the database

- Foreign keys everywhere; deleting a course cascades to its modules, lessons, objectives and quizzes (only DRAFT courses can be deleted by the API).
- CHECK constraints on every enum-like column, on `points > 0`, `passing_score` 0–100, `max_attempts ≥ 1`, `mastery` 0–1, `progress_percent` 0–100.
- Unique constraints: one enrollment per (student, course), one progress row per (student, lesson), one skill row per (student, objective), objective code per course.
- Business rules that need several rows (prerequisite cycles, "publish needs a lesson/question", "quiz locked after the first attempt") are enforced in the services and covered by tests.

## 5. Operations

```bash
docker compose exec postgres psql -U edusmart -d edusmart                 # SQL shell
docker compose exec postgres pg_dump -U edusmart edusmart > backup.sql   # backup
cat backup.sql | docker compose exec -T postgres psql -U edusmart -d edusmart   # restore into an empty database
```

The full DDL is reproduced in Chapter 5 of [`EDUSMART_GUIDE.md`](EDUSMART_GUIDE.md) (generated from the migration files, so it cannot drift).
