-- =====================================================================
-- EduSmart — initial schema (PostgreSQL 16)
-- Every table uses a BIGINT identity primary key and TIMESTAMPTZ dates.
-- =====================================================================

-- ---------- Identity & access -------------------------------------------------

CREATE TABLE roles (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(20)  NOT NULL UNIQUE,      -- ADMIN, TEACHER, STUDENT
    description VARCHAR(255)
);

INSERT INTO roles (name, description) VALUES
    ('ADMIN',   'Platform administrator'),
    ('TEACHER', 'Course author and instructor'),
    ('STUDENT', 'Learner');

CREATE TABLE users (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email          VARCHAR(255) NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,
    first_name     VARCHAR(80)  NOT NULL,
    last_name      VARCHAR(80)  NOT NULL,
    role_id        BIGINT       NOT NULL REFERENCES roles (id),
    enabled        BOOLEAN      NOT NULL DEFAULT TRUE,
    last_login_at  TIMESTAMPTZ,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);
-- Case-insensitive uniqueness of e-mail addresses.
CREATE UNIQUE INDEX ux_users_email_lower ON users (lower(email));
CREATE INDEX ix_users_role ON users (role_id);

CREATE TABLE student_profiles (
    user_id        BIGINT PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    bio            VARCHAR(1000),
    education_level VARCHAR(80),
    learning_goal  VARCHAR(500)
);

CREATE TABLE teacher_profiles (
    user_id        BIGINT PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    bio            VARCHAR(1000),
    expertise      VARCHAR(255),
    website        VARCHAR(255)
);

-- Refresh tokens are opaque random strings; only their SHA-256 hash is stored.
CREATE TABLE refresh_tokens (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  VARCHAR(64)     NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ  NOT NULL,
    revoked_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_refresh_tokens_user ON refresh_tokens (user_id);

CREATE TABLE platform_settings (
    setting_key   VARCHAR(80) PRIMARY KEY,
    setting_value VARCHAR(500) NOT NULL,
    description   VARCHAR(255),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO platform_settings (setting_key, setting_value, description) VALUES
    ('platform.name',            'EduSmart', 'Name displayed in the interface'),
    ('registration.enabled',     'true',     'Allow visitors to self-register as students'),
    ('quiz.default-max-attempts','3',        'Default attempt limit for new quizzes'),
    ('reminder.inactivity-days', '7',        'Days of inactivity before a student reminder');

-- ---------- Courses & content -------------------------------------------------

CREATE TABLE course_categories (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(80)  NOT NULL UNIQUE,
    slug        VARCHAR(80)  NOT NULL UNIQUE,
    description VARCHAR(500)
);

CREATE TABLE courses (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    teacher_id     BIGINT       NOT NULL REFERENCES users (id),
    category_id    BIGINT       REFERENCES course_categories (id) ON DELETE SET NULL,
    title          VARCHAR(200) NOT NULL,
    summary        VARCHAR(500) NOT NULL,
    description    TEXT,
    difficulty     VARCHAR(20)  NOT NULL CHECK (difficulty IN ('BEGINNER','INTERMEDIATE','ADVANCED')),
    status         VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED','ARCHIVED')),
    thumbnail_path VARCHAR(255),
    language       VARCHAR(10)  NOT NULL DEFAULT 'en',
    published_at   TIMESTAMPTZ,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_courses_teacher ON courses (teacher_id);
CREATE INDEX ix_courses_catalog ON courses (status, category_id, difficulty);

-- A course may require other courses (course-level prerequisites).
CREATE TABLE course_prerequisites (
    course_id        BIGINT NOT NULL REFERENCES courses (id) ON DELETE CASCADE,
    prerequisite_id  BIGINT NOT NULL REFERENCES courses (id) ON DELETE CASCADE,
    PRIMARY KEY (course_id, prerequisite_id),
    CHECK (course_id <> prerequisite_id)
);

CREATE TABLE modules (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    course_id   BIGINT       NOT NULL REFERENCES courses (id) ON DELETE CASCADE,
    title       VARCHAR(200) NOT NULL,
    description VARCHAR(1000),
    position    INT          NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_modules_course ON modules (course_id, position);

CREATE TABLE lessons (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    module_id         BIGINT       NOT NULL REFERENCES modules (id) ON DELETE CASCADE,
    title             VARCHAR(200) NOT NULL,
    content           TEXT,
    video_url         VARCHAR(500),
    estimated_minutes INT          NOT NULL DEFAULT 10 CHECK (estimated_minutes BETWEEN 1 AND 600),
    position          INT          NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_lessons_module ON lessons (module_id, position);

CREATE TABLE learning_resources (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    lesson_id   BIGINT       NOT NULL REFERENCES lessons (id) ON DELETE CASCADE,
    type        VARCHAR(10)  NOT NULL CHECK (type IN ('PDF','LINK','VIDEO')),
    title       VARCHAR(200) NOT NULL,
    url         VARCHAR(500),            -- LINK / VIDEO
    file_path   VARCHAR(255),            -- PDF (stored file name)
    file_size   BIGINT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK ((type = 'PDF' AND file_path IS NOT NULL) OR (type <> 'PDF' AND url IS NOT NULL))
);
CREATE INDEX ix_resources_lesson ON learning_resources (lesson_id);

CREATE TABLE learning_objectives (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    course_id   BIGINT       NOT NULL REFERENCES courses (id) ON DELETE CASCADE,
    code        VARCHAR(20)  NOT NULL,
    title       VARCHAR(255) NOT NULL,
    description VARCHAR(1000),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (course_id, code)
);

CREATE TABLE lesson_objectives (
    lesson_id     BIGINT NOT NULL REFERENCES lessons (id) ON DELETE CASCADE,
    objective_id  BIGINT NOT NULL REFERENCES learning_objectives (id) ON DELETE CASCADE,
    PRIMARY KEY (lesson_id, objective_id)
);
CREATE INDEX ix_lesson_objectives_objective ON lesson_objectives (objective_id);

CREATE TABLE objective_prerequisites (
    objective_id     BIGINT NOT NULL REFERENCES learning_objectives (id) ON DELETE CASCADE,
    prerequisite_id  BIGINT NOT NULL REFERENCES learning_objectives (id) ON DELETE CASCADE,
    PRIMARY KEY (objective_id, prerequisite_id),
    CHECK (objective_id <> prerequisite_id)
);

-- ---------- Enrollment & progress --------------------------------------------

CREATE TABLE enrollments (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id       BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    course_id        BIGINT       NOT NULL REFERENCES courses (id) ON DELETE CASCADE,
    status           VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','COMPLETED','DROPPED')),
    progress_percent NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (progress_percent BETWEEN 0 AND 100),
    enrolled_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    completed_at     TIMESTAMPTZ,
    last_activity_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    last_reminder_at TIMESTAMPTZ,
    UNIQUE (student_id, course_id)
);
CREATE INDEX ix_enrollments_course ON enrollments (course_id, status);

CREATE TABLE lesson_progress (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id         BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    lesson_id          BIGINT      NOT NULL REFERENCES lessons (id) ON DELETE CASCADE,
    completed          BOOLEAN     NOT NULL DEFAULT FALSE,
    completed_at       TIMESTAMPTZ,
    time_spent_seconds INT         NOT NULL DEFAULT 0 CHECK (time_spent_seconds >= 0),
    last_viewed_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (student_id, lesson_id)
);
CREATE INDEX ix_lesson_progress_lesson ON lesson_progress (lesson_id);

-- ---------- Assessment --------------------------------------------------------

CREATE TABLE quizzes (
    id                        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    course_id                 BIGINT       NOT NULL REFERENCES courses (id) ON DELETE CASCADE,
    module_id                 BIGINT       REFERENCES modules (id) ON DELETE SET NULL,
    lesson_id                 BIGINT       REFERENCES lessons (id) ON DELETE SET NULL,
    title                     VARCHAR(200) NOT NULL,
    description               VARCHAR(1000),
    kind                      VARCHAR(20)  NOT NULL DEFAULT 'FORMATIVE' CHECK (kind IN ('FORMATIVE','SUMMATIVE')),
    difficulty                VARCHAR(10)  NOT NULL DEFAULT 'MEDIUM' CHECK (difficulty IN ('EASY','MEDIUM','HARD')),
    status                    VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT','PUBLISHED','ARCHIVED')),
    source                    VARCHAR(10)  NOT NULL DEFAULT 'MANUAL' CHECK (source IN ('MANUAL','AI')),
    duration_minutes          INT          CHECK (duration_minutes IS NULL OR duration_minutes BETWEEN 1 AND 300),
    passing_score             INT          NOT NULL DEFAULT 70 CHECK (passing_score BETWEEN 0 AND 100),
    max_attempts              INT          NOT NULL DEFAULT 3 CHECK (max_attempts BETWEEN 1 AND 20),
    shuffle_questions         BOOLEAN      NOT NULL DEFAULT FALSE,
    show_answers_after_submit BOOLEAN      NOT NULL DEFAULT TRUE,
    published_at              TIMESTAMPTZ,
    created_at                TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at                TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_quizzes_course ON quizzes (course_id, status);

CREATE TABLE questions (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    quiz_id               BIGINT        NOT NULL REFERENCES quizzes (id) ON DELETE CASCADE,
    learning_objective_id BIGINT        REFERENCES learning_objectives (id) ON DELETE SET NULL,
    type                  VARCHAR(20)   NOT NULL CHECK (type IN ('SINGLE_CHOICE','MULTIPLE_SELECT','TRUE_FALSE','SHORT_ANSWER')),
    statement             TEXT          NOT NULL,
    explanation           TEXT,
    difficulty            VARCHAR(10)   NOT NULL DEFAULT 'MEDIUM' CHECK (difficulty IN ('EASY','MEDIUM','HARD')),
    points                NUMERIC(6,2)  NOT NULL DEFAULT 1 CHECK (points > 0),
    position              INT           NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_questions_quiz ON questions (quiz_id, position);
CREATE INDEX ix_questions_objective ON questions (learning_objective_id);

-- For choice questions: the options. For SHORT_ANSWER: the accepted answers (all correct = TRUE).
CREATE TABLE answer_options (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    question_id  BIGINT       NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
    text         VARCHAR(1000) NOT NULL,
    correct      BOOLEAN      NOT NULL DEFAULT FALSE,
    position     INT          NOT NULL DEFAULT 0
);
CREATE INDEX ix_answer_options_question ON answer_options (question_id);

CREATE TABLE quiz_attempts (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    quiz_id          BIGINT       NOT NULL REFERENCES quizzes (id) ON DELETE CASCADE,
    student_id       BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    attempt_number   INT          NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'IN_PROGRESS'
                     CHECK (status IN ('IN_PROGRESS','PENDING_REVIEW','GRADED')),
    started_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at       TIMESTAMPTZ,
    submitted_at     TIMESTAMPTZ,
    late             BOOLEAN      NOT NULL DEFAULT FALSE,
    earned_points    NUMERIC(8,2),
    max_points       NUMERIC(8,2),
    score_percent    NUMERIC(5,2) CHECK (score_percent IS NULL OR score_percent BETWEEN 0 AND 100),
    passed           BOOLEAN,
    UNIQUE (quiz_id, student_id, attempt_number)
);
CREATE INDEX ix_attempts_student ON quiz_attempts (student_id, submitted_at DESC);
CREATE INDEX ix_attempts_quiz ON quiz_attempts (quiz_id, status);
-- At most one unfinished attempt per student and quiz.
CREATE UNIQUE INDEX ux_attempts_one_in_progress ON quiz_attempts (quiz_id, student_id) WHERE status = 'IN_PROGRESS';

CREATE TABLE student_answers (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    attempt_id     BIGINT        NOT NULL REFERENCES quiz_attempts (id) ON DELETE CASCADE,
    question_id    BIGINT        NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
    text_answer    VARCHAR(2000),
    grading_status VARCHAR(20)   NOT NULL CHECK (grading_status IN ('AUTO_GRADED','PENDING_REVIEW','MANUALLY_GRADED')),
    awarded_points NUMERIC(6,2)  NOT NULL DEFAULT 0,
    correct        BOOLEAN,
    feedback       VARCHAR(1000),
    graded_by      BIGINT        REFERENCES users (id) ON DELETE SET NULL,
    graded_at      TIMESTAMPTZ,
    UNIQUE (attempt_id, question_id)
);
CREATE INDEX ix_student_answers_question ON student_answers (question_id);
CREATE INDEX ix_student_answers_pending ON student_answers (grading_status) WHERE grading_status = 'PENDING_REVIEW';

-- Options selected by the student (many-to-many: answer <-> option).
CREATE TABLE student_answer_selections (
    student_answer_id BIGINT NOT NULL REFERENCES student_answers (id) ON DELETE CASCADE,
    answer_option_id  BIGINT NOT NULL REFERENCES answer_options (id) ON DELETE CASCADE,
    PRIMARY KEY (student_answer_id, answer_option_id)
);

-- ---------- Adaptive learning -------------------------------------------------

CREATE TABLE student_skills (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id         BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    objective_id       BIGINT       NOT NULL REFERENCES learning_objectives (id) ON DELETE CASCADE,
    mastery            NUMERIC(4,3) NOT NULL CHECK (mastery BETWEEN 0 AND 1),
    level              VARCHAR(20)  NOT NULL CHECK (level IN ('WEAK','DEVELOPING','PROFICIENT')),
    evidence_count     INT          NOT NULL DEFAULT 0,
    last_score         NUMERIC(4,3),
    last_assessed_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (student_id, objective_id)
);
CREATE INDEX ix_student_skills_objective ON student_skills (objective_id);

CREATE TABLE learning_paths (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    course_id     BIGINT       NOT NULL REFERENCES courses (id) ON DELETE CASCADE,
    summary       VARCHAR(500),
    generated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (student_id, course_id)
);

CREATE TABLE recommendations (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id         BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    course_id          BIGINT       NOT NULL REFERENCES courses (id) ON DELETE CASCADE,
    learning_path_id   BIGINT       REFERENCES learning_paths (id) ON DELETE CASCADE,
    objective_id       BIGINT       REFERENCES learning_objectives (id) ON DELETE SET NULL,
    lesson_id          BIGINT       REFERENCES lessons (id) ON DELETE CASCADE,
    quiz_id            BIGINT       REFERENCES quizzes (id) ON DELETE CASCADE,
    type               VARCHAR(30)  NOT NULL CHECK (type IN
                       ('STUDY_PREREQUISITE','REVIEW_LESSON','RETRY_QUIZ','ADVANCED_QUIZ','CONTINUE_LESSON')),
    title              VARCHAR(255) NOT NULL,
    reason             VARCHAR(1000) NOT NULL,
    score              NUMERIC(5,2) NOT NULL,
    priority           VARCHAR(10)  NOT NULL CHECK (priority IN ('HIGH','MEDIUM','LOW')),
    status             VARCHAR(20)  NOT NULL DEFAULT 'PENDING'
                       CHECK (status IN ('PENDING','COMPLETED','DISMISSED','SUPERSEDED')),
    rank               INT          NOT NULL DEFAULT 0,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_recommendations_student ON recommendations (student_id, course_id, status);

-- ---------- AI & notifications ------------------------------------------------

CREATE TABLE ai_quiz_generations (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    teacher_id        BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    course_id         BIGINT       NOT NULL REFERENCES courses (id) ON DELETE CASCADE,
    module_id         BIGINT       REFERENCES modules (id) ON DELETE SET NULL,
    lesson_id         BIGINT       REFERENCES lessons (id) ON DELETE SET NULL,
    topic             VARCHAR(255) NOT NULL,
    difficulty        VARCHAR(10)  NOT NULL CHECK (difficulty IN ('EASY','MEDIUM','HARD')),
    question_count    INT          NOT NULL CHECK (question_count BETWEEN 1 AND 20),
    question_types    VARCHAR(120) NOT NULL,          -- comma separated QuestionType names
    status            VARCHAR(20)  NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','SUCCEEDED','FAILED')),
    provider          VARCHAR(40),
    model             VARCHAR(80),
    error_message     VARCHAR(1000),
    quiz_id           BIGINT       REFERENCES quizzes (id) ON DELETE SET NULL,
    duration_ms       BIGINT,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_ai_generations_teacher ON ai_quiz_generations (teacher_id, created_at DESC);

CREATE TABLE notifications (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type        VARCHAR(30)  NOT NULL CHECK (type IN
                ('ENROLLMENT','NEW_ASSESSMENT','QUIZ_RESULT','RECOMMENDATION','TEACHER_ACTIVITY','REMINDER','SYSTEM')),
    title       VARCHAR(200) NOT NULL,
    message     VARCHAR(1000) NOT NULL,
    link        VARCHAR(255),
    read_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_notifications_user ON notifications (user_id, created_at DESC);
CREATE INDEX ix_notifications_unread ON notifications (user_id) WHERE read_at IS NULL;
