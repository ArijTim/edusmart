# EduSmart — Complete Technical Guide

> **Adaptive Learning & Intelligent Education Platform**
> Learning document for developers who want to understand EduSmart from A to Z and defend it in a technical interview.

**How to read this guide.** Chapters 1–3 describe the *problem* and the *functional* side. Chapters 4–8 describe the *technical foundations* (architecture, database, Spring Boot, security, React). Chapters 9–15 describe each *business engine* (content, quizzes, analytics, adaptive learning, LLM, AI service, notifications). Chapters 16–18 cover *deployment, testing and end-to-end workflows*. Chapter 19 is an honest list of *limitations*. Chapter 20 is the *interview question bank*.

**Naming convention.** Every name used in this guide (Java packages, classes, tables, endpoints, React files) is the real name used in the repository. When something is a future improvement and **not** implemented, it is explicitly marked **(future)**.

**Status markers** used in the guide:

| Marker | Meaning |
|---|---|
| ✅ | Implemented and covered by an automated test or a verified manual run |
| 🔶 | Implemented, verified manually only |
| 🔮 | Future improvement — not implemented |

The exact verification status of each feature is tracked in [`DEVELOPMENT_PROGRESS.md`](../DEVELOPMENT_PROGRESS.md).

---

## Table of Contents

1. [Project Introduction](#chapter-1--project-introduction)
2. [E-Learning and Adaptive Learning Fundamentals](#chapter-2--e-learning-and-adaptive-learning-fundamentals)
3. [Functional Analysis and Use Cases](#chapter-3--functional-analysis-and-use-cases)
4. [Software Architecture](#chapter-4--software-architecture)
5. [Database Design with PostgreSQL](#chapter-5--database-design-with-postgresql)
6. [Spring Boot Backend](#chapter-6--spring-boot-backend)
7. [Spring Security and Authentication](#chapter-7--spring-security-and-authentication)
8. [React and TypeScript Frontend](#chapter-8--react-and-typescript-frontend)
9. [Educational Content Management](#chapter-9--educational-content-management)
10. [Assessment and Quiz Engine](#chapter-10--assessment-and-quiz-engine)
11. [Student Performance Analytics](#chapter-11--student-performance-analytics)
12. [Adaptive Learning and Recommendation Engine](#chapter-12--adaptive-learning-and-recommendation-engine)
13. [LLM-Powered Educational Assistant](#chapter-13--llm-powered-educational-assistant)
14. [Python FastAPI AI Service](#chapter-14--python-fastapi-ai-service)
15. [Notifications and User Experience](#chapter-15--notifications-and-user-experience)
16. [Docker and Deployment](#chapter-16--docker-and-deployment)
17. [Testing and Quality Assurance](#chapter-17--testing-and-quality-assurance)
18. [Complete Application Workflows](#chapter-18--complete-application-workflows)
19. [Limitations and Future Improvements](#chapter-19--limitations-and-future-improvements)
20. [Technical Interview Preparation](#chapter-20--technical-interview-preparation)

---

# Chapter 1 — Project Introduction

## 1.1 What EduSmart is

EduSmart is a web platform where **teachers** publish structured courses and assessments, **students** follow those courses and take quizzes, and the platform **analyses each student's results per learning objective** to recommend what that student should study next. A Large Language Model (LLM) assists teachers by drafting quizzes, which the teacher always reviews before publishing.

In one sentence: *EduSmart is a Learning Management System with an explainable adaptive-learning engine and an LLM-assisted quiz authoring tool.*

It is made of four runtime components:

| Component | Technology | Responsibility |
|---|---|---|
| `frontend/` | React 19, TypeScript, Vite, Tailwind CSS, TanStack Query | User interface for the three roles |
| `backend/` | Java 17, Spring Boot 3.5, Spring Security, JPA/Hibernate | Business rules, security, persistence, grading, analytics, recommendations |
| `python-ai-service/` | Python 3.11+, FastAPI, Pydantic | LLM communication, prompt construction, validation of generated content |
| PostgreSQL 16 | Relational database | Single source of truth |

## 1.2 What an e-learning platform is

An e-learning platform delivers educational content and assessments through a computer network. At minimum it lets an institution **publish content**, **register learners**, **control access**, **evaluate learners** and **track progress**. Coursera and Udemy are e-learning *marketplaces*; Moodle is an institutional *LMS*. EduSmart sits closer to an LMS: a teacher owns courses, students enroll, the platform tracks everything.

## 1.3 What adaptive learning means

**Adaptive learning** is the idea that the learning experience should change according to what a specific learner knows or does not know. A traditional course gives every learner the same sequence. An adaptive platform observes evidence (quiz answers, completed lessons) and adjusts *what is recommended next*.

EduSmart's adaptation works at the level of **learning objectives** (for example, "Explain inheritance in Java"). Each question of a quiz is tagged with one objective. After every graded attempt, EduSmart updates a **mastery score** per (student, objective) and regenerates a **learning path**: an ordered list of recommendations (review a lesson, study a prerequisite, retry a quiz, take an advanced quiz…), each with a human-readable reason.

## 1.4 The problem EduSmart solves

| Problem in a classic course | How EduSmart addresses it |
|---|---|
| A quiz gives a single score (e.g. 55 %) that does not say *what* the student misunderstood | Scores are broken down **per learning objective** |
| The teacher cannot follow 200 students individually | Teacher analytics show the **most difficult objectives** and the score distribution |
| Students do not know what to revise | The **recommendation engine** points to the exact lessons linked to weak objectives, with a reason |
| Writing good quizzes is slow | The **AI Quiz Generator** drafts questions; the teacher edits and approves them |
| Students drop out silently | **Notifications** and inactivity **reminders** |

## 1.5 Traditional learning vs adaptive learning

| Dimension | Traditional | Adaptive (EduSmart) |
|---|---|---|
| Sequence | Same for everyone | Same course structure, but personalised *recommendations* on top |
| Assessment use | Grade only (summative) | Grade **and** diagnostic signal (formative) |
| Granularity | Course or quiz score | Learning objective mastery |
| Feedback | Delayed, generic | Immediate, explained per question (when the teacher allows it) |
| Teacher insight | Average score | Per-objective difficulty, distribution, completion rate |

## 1.6 Main actors

- **Administrator (`ADMIN`)** — manages users, roles, categories, platform settings; sees global analytics and all enrollments.
- **Teacher (`TEACHER`)** — owns courses; creates modules, lessons, resources, learning objectives, quizzes; uses the AI Quiz Generator; grades short answers that need manual review; sees analytics for *their own* courses only.
- **Student (`STUDENT`)** — browses the published catalog, enrolls, studies lessons, takes quizzes, receives recommendations and explanations of their performance.

There is also a **non-human actor**: the **LLM provider** (configured through environment variables, a deterministic mock by default).

## 1.7 Functional requirements

| ID | Requirement |
|---|---|
| FR-01 | A visitor can register as a student; administrators create teacher and admin accounts |
| FR-02 | Users authenticate with email + password and receive a JWT access token and a refresh token |
| FR-03 | Administrators list, search, enable/disable users and manage course categories and platform settings |
| FR-04 | Teachers create, edit, publish courses; delete only unpublished (`DRAFT`) courses |
| FR-05 | Teachers organise courses into modules and lessons; lessons hold text, a video URL, PDF and link resources and learning objectives |
| FR-06 | Students browse, search and filter published courses and enroll |
| FR-07 | Enrolled students access lesson content and mark lessons as completed; time spent is recorded |
| FR-08 | Teachers create quizzes with four question types, duration, passing score and attempt limit, and publish them |
| FR-09 | Students start attempts, submit answers and receive a server-side computed score |
| FR-10 | Short answers that do not match an accepted answer go to the teacher for manual grading |
| FR-11 | The platform maintains a mastery score per student and learning objective |
| FR-12 | The platform generates explainable, prioritised recommendations and a learning path per course |
| FR-13 | Teachers generate quiz drafts with an LLM, edit, delete, regenerate individual questions, and publish manually |
| FR-14 | Students receive an AI-written explanation of their performance, computed from their real aggregated results |
| FR-15 | In-app notifications with read/unread status for enrollment, new assessments, results, recommendations, teacher activity, reminders |
| FR-16 | Dashboards for each role computed from database data |

## 1.8 Non-functional requirements

| Category | Requirement | How it is met |
|---|---|---|
| Security | Passwords never stored in clear | BCrypt (cost 10) |
| Security | Stateless API authentication | JWT HS256 access token (15 min) + rotating refresh token in an `HttpOnly` cookie |
| Security | Least privilege | Role-based access + ownership checks in services |
| Confidentiality | Answer keys never leave the server before submission | Dedicated delivery DTOs without correctness fields + JSON-level test |
| Integrity | Consistent data | Foreign keys, `CHECK` and `UNIQUE` constraints, `@Transactional` services, Flyway migrations |
| Reliability | AI outage does not break the platform | Timeouts, retries, error mapping; every non-AI feature works without the AI service |
| Maintainability | Modules with clear boundaries | Package-by-feature modular monolith |
| Portability | One-command start | Docker Compose |
| Observability | Diagnose problems | Structured logs, `/actuator/health`, FastAPI `/health` |
| Usability | Accessible, responsive UI | Semantic HTML, labelled inputs, keyboard focus styles, responsive layouts |

## 1.9 Main use cases (summary)

Register · Log in · Manage users · Manage categories · Create course · Organise content · Publish course · Browse catalog · Enroll · Study lesson · Complete lesson · Create quiz · Generate quiz with AI · Review AI quiz · Publish quiz · Take quiz · Grade short answer · View results · View learning path · Act on recommendation · View analytics · Read notifications. Diagrams are in Chapter 3.

## 1.10 Complete application workflow (bird's-eye view)

```mermaid
flowchart LR
  A[Admin creates teacher] --> B[Teacher builds course<br/>modules, lessons, objectives]
  B --> C[Teacher creates quiz<br/>manually or with AI]
  C --> D[Teacher publishes course and quiz]
  D --> E[Student registers and enrolls]
  E --> F[Student studies lessons]
  F --> G[Student takes quiz]
  G --> H[Server grades attempt]
  H --> I[Mastery per objective updated]
  I --> J[Recommendations + learning path regenerated]
  J --> F
  H --> K[Teacher & admin analytics]
```

## 1.11 A practical example: Sara learns Java

1. **Sara** registers as a student and enrolls in *Java Fundamentals*, published by teacher **Mr. Haddad**. She receives an enrollment notification; Mr. Haddad receives a "new student" notification.
2. The course has three modules. Module 2, *Object-Oriented Programming*, contains lessons *Classes and Objects*, *Inheritance*, *Polymorphism*. The course defines learning objectives such as `OOP-1 Create classes and objects`, `OOP-2 Apply inheritance`, `OOP-3 Use polymorphism`, with `OOP-1` declared as a prerequisite of `OOP-2`.
3. Sara reads the lessons and marks two of them completed. Her course progress becomes 2/9 lessons = 22 %.
4. She takes the quiz *OOP Checkpoint* (10 questions, passing score 70 %). She scores 55 %. The server computes the score per objective: `OOP-1` 100 %, `OOP-2` 33 %, `OOP-3` 25 %.
5. Her mastery is updated: `OOP-2` and `OOP-3` become **WEAK**.
6. The recommendation engine produces her learning path:
   - **HIGH** — *Review lesson "Polymorphism"* — "You scored 25 % on *Use polymorphism* in *OOP Checkpoint*."
   - **HIGH** — *Review lesson "Inheritance"* — "You scored 33 % on *Apply inheritance*."
   - **MEDIUM** — *Retry quiz "OOP Checkpoint"* — "You scored 55 %, the passing score is 70 %; 2 attempts left."
   - **LOW** — *Continue with lesson "Interfaces"* — next uncompleted lesson.
7. Sara clicks *Explain my performance*: the AI service receives only aggregated, anonymous numbers (objective titles and scores) and returns a short explanation and study advice.
8. Sara revises and retries the quiz: 85 %. Mastery for `OOP-2`/`OOP-3` rises, the old recommendations are superseded, and the engine now proposes the *advanced* quiz of the module.

## 1.12 Expected business value

- **For students:** clear guidance on what to revise; less time wasted re-reading material they already master.
- **For teachers:** faster quiz authoring, visibility on which objectives the class struggles with.
- **For institutions:** measurable engagement and completion indicators; a foundation that can later host ML-based personalisation.

---

# Chapter 2 — E-Learning and Adaptive Learning Fundamentals

Each concept follows the same pattern: **Definition → Purpose → Role in EduSmart → Example**.

### 2.1 LMS (Learning Management System)
- **Definition:** software that administers, delivers, tracks and reports on educational content and learners.
- **Purpose:** centralise courses, learners, assessments and results in one system.
- **In EduSmart:** the backend modules `course`, `module`, `lesson`, `enrollment`, `progress`, `assessment` together form the LMS core.
- **Example:** Moodle at a university; EduSmart for a training centre.

### 2.2 E-learning platform
- **Definition:** any platform that delivers learning through digital channels.
- **Purpose:** remove time and place constraints.
- **In EduSmart:** the React frontend makes courses available from any browser; content is served by the REST API.
- **Example:** Sara studies the *Inheritance* lesson at night from her laptop.

### 2.3 Course management
- **Definition:** the lifecycle of a course — creation, metadata, structuring, publication, archiving.
- **Purpose:** let teachers control what students see and when.
- **In EduSmart:** a `Course` has a `status` (`DRAFT`, `PUBLISHED`, `ARCHIVED`). Only `PUBLISHED` courses appear in the catalog; only `DRAFT` courses can be deleted.
- **Example:** Mr. Haddad keeps *Java Fundamentals* in `DRAFT` until all modules are ready.

### 2.4 Learning module
- **Definition:** a coherent unit of a course grouping related lessons.
- **Purpose:** give the course a navigable structure.
- **In EduSmart:** table `modules`, ordered by `position` inside a course.
- **Example:** Module 2 *Object-Oriented Programming*.

### 2.5 Lesson
- **Definition:** the smallest teaching unit a student studies in one sitting.
- **Purpose:** carry content and be the unit of progress tracking.
- **In EduSmart:** table `lessons` with Markdown `content`, optional `video_url`, `estimated_minutes`, ordered by `position`.
- **Example:** lesson *Polymorphism* with a 12-minute video and a PDF cheat sheet.

### 2.6 Educational resource
- **Definition:** a supporting material attached to a lesson.
- **Purpose:** offer complementary formats.
- **In EduSmart:** table `learning_resources`, `type` ∈ {`PDF`, `LINK`, `VIDEO`}. PDFs are uploaded and served only to authorised users.
- **Example:** *Oracle Java tutorial — Inheritance* as a `LINK`.

### 2.7 Enrollment
- **Definition:** the registration of a student in a course.
- **Purpose:** grant access and start progress tracking.
- **In EduSmart:** table `enrollments`, unique on (`student_id`, `course_id`), with `status` (`ACTIVE`, `COMPLETED`, `DROPPED`), `progress_percent`, `enrolled_at`, `completed_at`, `last_activity_at`.
- **Example:** Sara's enrollment becomes `COMPLETED` when all lessons are completed.

### 2.8 Learning path
- **Definition:** an ordered sequence of activities for a learner to reach the objectives.
- **Purpose:** turn diagnosis into an actionable plan.
- **In EduSmart:** table `learning_paths` (one per student and course) owning ranked `recommendations`. Regenerated after each graded attempt.
- **Example:** Sara's path: review *Polymorphism* → review *Inheritance* → retry the quiz.

### 2.9 Learning objective
- **Definition:** a measurable statement of what a learner should be able to do ("Apply inheritance to reuse behaviour").
- **Purpose:** make assessment diagnostic.
- **In EduSmart:** table `learning_objectives` (per course, with a short `code`), linked to lessons (`lesson_objectives`) and to questions (`questions.learning_objective_id`), with prerequisites (`objective_prerequisites`).
- **Example:** `OOP-2 Apply inheritance`, prerequisite `OOP-1`.

### 2.10 Assessment
- **Definition:** any activity that collects evidence of learning.
- **Purpose:** measure and diagnose.
- **In EduSmart:** a `Quiz` with `Question`s, `AnswerOption`s and `QuizAttempt`s.
- **Example:** *OOP Checkpoint*, 10 questions, 15 minutes, passing score 70 %, 3 attempts.

### 2.11 Formative vs summative evaluation
- **Definition:** *formative* assessment supports learning while it happens (low stakes, feedback); *summative* assessment certifies learning at the end (high stakes).
- **Purpose:** formative → improve; summative → certify.
- **In EduSmart:** a quiz has a `kind` field (`FORMATIVE` or `SUMMATIVE`). Formative quizzes typically allow several attempts and show explanations (`show_answers_after_submit = true`); summative quizzes typically allow one attempt and hide the answer key. Both feed the mastery model.
- **Example:** *OOP Checkpoint* is formative; *Final Exam* is summative.

### 2.12 Adaptive learning
- **Definition:** adapting the learning experience to each learner's state.
- **Purpose:** focus effort where it is needed.
- **In EduSmart:** the `recommendation` module (Chapter 12).
- **Example:** two students in the same course receive different learning paths.

### 2.13 Personalised learning
- **Definition:** broader than adaptive — includes learner choices, pace, goals.
- **Purpose:** learner autonomy and relevance.
- **In EduSmart:** students choose their courses and pace; the platform personalises recommendations. Learner-defined goals are 🔮 future.
- **Example:** Sara may dismiss a recommendation she considers irrelevant.

### 2.14 Learning analytics
- **Definition:** measurement, collection, analysis and reporting of data about learners to improve learning.
- **Purpose:** make decisions based on evidence.
- **In EduSmart:** module `analytics` computes dashboards with SQL aggregations over `enrollments`, `lesson_progress`, `quiz_attempts`, `student_answers`, `student_skills`.
- **Example:** "Objective `OOP-3` has a 41 % average success rate — the hardest in the course."

### 2.15 Student engagement
- **Definition:** the degree of active participation of a learner.
- **Purpose:** an early predictor of dropout.
- **In EduSmart:** measured through `last_activity_at`, completed lessons, attempts, time spent. Students inactive for 7 days receive a reminder notification.
- **Example:** Karim has not opened his course for 8 days → reminder.

### 2.16 Learning progress
- **Definition:** how far a learner has gone through a course.
- **Purpose:** motivation and completion tracking.
- **In EduSmart:** `progress_percent = completed lessons / total lessons × 100`, recomputed in `ProgressService` whenever a lesson is completed.
- **Example:** 6 of 9 lessons → 67 %.

---

# Chapter 3 — Functional Analysis and Use Cases

## 3.1 Use case diagram

```mermaid
flowchart LR
  Admin((Administrator))
  Teacher((Teacher))
  Student((Student))
  LLM((LLM provider))

  subgraph EduSmart
    UC1[Log in / Log out]
    UC2[Register]
    UC3[Manage users & roles]
    UC4[Manage categories & settings]
    UC5[View global analytics]
    UC6[Create / edit course]
    UC7[Organise modules & lessons]
    UC8[Define learning objectives]
    UC9[Publish course]
    UC10[Create quiz]
    UC11[Generate quiz with AI]
    UC12[Review & publish quiz]
    UC13[Grade short answers]
    UC14[View course analytics]
    UC15[Browse & search catalog]
    UC16[Enroll]
    UC17[Study & complete lessons]
    UC18[Take quiz]
    UC19[View results]
    UC20[Follow learning path]
    UC21[Get AI performance explanation]
    UC22[Read notifications]
  end

  Admin --- UC1 & UC3 & UC4 & UC5 & UC22
  Teacher --- UC1 & UC6 & UC7 & UC8 & UC9 & UC10 & UC11 & UC12 & UC13 & UC14 & UC22
  Student --- UC1 & UC2 & UC15 & UC16 & UC17 & UC18 & UC19 & UC20 & UC21 & UC22
  UC11 --- LLM
  UC21 --- LLM
```

## 3.2 Workflows

### Registration and authentication
1. Visitor submits name, email, password on `/register`. → `POST /api/auth/register`.
2. Backend validates (email format, password ≥ 8 chars with a letter and a digit, unique email), hashes the password with BCrypt, creates `users` row with role `STUDENT` and a `student_profiles` row.
3. Backend returns an access token (JSON body) and sets the refresh token in an `HttpOnly` cookie.
4. Login (`POST /api/auth/login`) does the same after checking credentials and the `enabled` flag.
5. When the access token expires, the frontend calls `POST /api/auth/refresh`; the refresh token is **rotated** (old one revoked, new one issued).
6. Logout (`POST /api/auth/logout`) revokes the refresh token and clears the cookie.

Self-registration can be disabled by the administrator through the platform setting `registration.enabled`.

### Role management
Administrators create `TEACHER` or `ADMIN` accounts (`POST /api/admin/users`) and enable/disable accounts (`PATCH /api/admin/users/{id}/status`). An administrator cannot disable their own account (prevents lock-out).

### Course creation and publication
1. Teacher creates a course (`POST /api/teacher/courses`): title, summary, description, category, difficulty (`BEGINNER`/`INTERMEDIATE`/`ADVANCED`), prerequisites (other published courses), optional thumbnail. Status = `DRAFT`.
2. Teacher adds modules and lessons, objectives and quizzes.
3. Teacher publishes (`POST /api/teacher/courses/{id}/publish`). Rule: a course needs at least one module containing at least one lesson to be published.
4. Published courses can still be edited; only `DRAFT` courses can be deleted, a published course can be `ARCHIVED` (hidden from the catalog, still accessible to enrolled students).

### Module and lesson management
Modules and lessons have a `position`. Endpoints exist to create, update (including position) and delete them. All operations check that the current teacher owns the course.

### Student enrollment
`POST /api/courses/{id}/enroll`. Rules: course must be `PUBLISHED`; no duplicate enrollment (re-enrolling a `DROPPED` enrollment re-activates it); notifications sent to student and teacher.

### Lesson completion
`POST /api/lessons/{id}/complete` → creates/updates `lesson_progress` (`completed = true`, `completed_at`), recomputes `progress_percent`; if 100 % the enrollment becomes `COMPLETED`. `POST /api/lessons/{id}/time` adds studied seconds (the frontend sends a heartbeat every 30 seconds while the lesson page is visible; the server caps each call at 120 seconds).

### Quiz creation, submission and automatic grading
Detailed in Chapter 10. Teacher creates a quiz (always `DRAFT`), adds questions, publishes. Student starts an attempt (receives questions **without** correctness info), submits, server grades, stores, updates mastery, regenerates recommendations, notifies.

### Performance tracking, recommendations, AI generation, analytics
Detailed in Chapters 11, 12, 13. Summary:
- Every graded attempt updates `student_skills`.
- `RecommendationService.regenerate(studentId, courseId)` rebuilds the learning path.
- AI quiz generation produces a `DRAFT` quiz with `source = AI`; publication is a separate, explicit teacher action.
- Teacher analytics are limited to the teacher's courses; admin analytics are platform-wide.

## 3.3 Activity diagrams

**Taking a quiz**

```mermaid
flowchart TD
  S([Student opens quiz]) --> A{Enrolled & quiz published?}
  A -- no --> X([403 / 404])
  A -- yes --> B{Attempts left?}
  B -- no --> Y([409: attempt limit reached])
  B -- yes --> C{Unfinished attempt exists?}
  C -- yes --> D[Resume it]
  C -- no --> E[Create attempt IN_PROGRESS<br/>expires_at = now + duration]
  D --> F[Answer questions]
  E --> F
  F --> G[Submit]
  G --> H{Within time limit + 30s grace?}
  H -- no --> I[Grade answers received, mark late]
  H -- yes --> J[Grade each answer]
  I --> J
  J --> K{Short answers pending review?}
  K -- yes --> L[Status PENDING_REVIEW<br/>notify teacher]
  K -- no --> M[Status GRADED<br/>score, passed]
  L --> N[Update mastery with graded questions]
  M --> N
  N --> O[Regenerate learning path]
  O --> P([Show result])
```

**AI quiz generation**

```mermaid
flowchart TD
  T([Teacher fills generator form]) --> V{Owns course? inputs valid?}
  V -- no --> E1([400 / 403])
  V -- yes --> R[Record ai_quiz_generations row PENDING]
  R --> P[Call Python /api/ai/generate-quiz]
  P --> Q{Valid response?}
  Q -- no --> F[Mark FAILED, return 502 with message]
  Q -- yes --> W[Spring re-validates questions]
  W --> D[Create Quiz DRAFT source=AI]
  D --> U[Mark SUCCEEDED, link quiz]
  U --> ED[Teacher previews, edits, deletes,<br/>regenerates questions]
  ED --> PB{Teacher clicks Publish?}
  PB -- no --> DR([Stays DRAFT])
  PB -- yes --> PUB([PUBLISHED + students notified])
```

## 3.4 User stories and acceptance criteria

| # | User story | Acceptance criteria |
|---|---|---|
| US-1 | As a visitor, I want to create a student account so that I can enroll in courses | Given a unique email and a valid password, an account with role STUDENT is created and I am logged in; duplicate email → 409 with a clear message; weak password → 400 with the field error |
| US-2 | As an administrator, I want to create a teacher account | Only ADMIN can call the endpoint; the teacher can log in with the provided password; a teacher profile is created |
| US-3 | As a teacher, I want to create a course draft | The course is created with status DRAFT and I am its owner; it does not appear in the public catalog |
| US-4 | As a teacher, I want to publish my course | Publishing a course without lessons returns 400; after publishing, the course appears in the catalog |
| US-5 | As a teacher, I must not modify another teacher's course | Any write on a course I do not own returns 403 |
| US-6 | As a student, I want to search the catalog by text, category and difficulty | Only PUBLISHED courses are returned, paginated and sorted |
| US-7 | As a student, I want to enroll in a course | Enrollment created once; second call returns 409; enrollment notification created |
| US-8 | As a student, I want to mark a lesson as completed | Progress percentage updated; completing all lessons sets enrollment COMPLETED |
| US-9 | As a student, I want to take a quiz | Delivery payload contains no correct answer or explanation; attempt limit enforced |
| US-10 | As a student, I want my score immediately | Score computed server-side; for multiple-select partial credit applies; result notification created |
| US-11 | As a student, I must not see other students' results | `GET /api/attempts/{id}` of another student returns 404 |
| US-12 | As a teacher, I want to grade short answers that were not auto-matched | Pending answers listed for my courses only; awarding points finalises the attempt score |
| US-13 | As a student, I want to know what to revise | After a graded attempt, my learning path lists recommendations with activity, reason, course, objective, priority, status |
| US-14 | As a teacher, I want the AI to draft a quiz | The result is a DRAFT quiz with source AI, never published automatically; LLM failure returns a readable error and nothing is created |
| US-15 | As a teacher, I want to regenerate one weak AI question | Only that question is replaced; it is not a duplicate of the others |
| US-16 | As a user, I want notifications | Unread count displayed; marking one or all as read works |
| US-17 | As an admin, I want global statistics | Numbers equal the database counts |

---

# Chapter 4 — Software Architecture

## 4.1 Architectural styles considered

| Style | Description | Pros | Cons |
|---|---|---|---|
| **Monolith** | One deployable unit with all features | Simple to build, test, deploy; one transaction scope | Can become a "big ball of mud" if not structured |
| **Layered architecture** | Code organised in horizontal layers: presentation → business → persistence | Clear responsibilities | On its own, a large app has huge `service/` folders mixing unrelated features |
| **Modular monolith** | One deployable unit, internally split into business modules with explicit dependencies; each module is layered | Monolith simplicity + feature boundaries; modules can be extracted later | Requires discipline to keep boundaries |
| **Microservices** | Each business capability is an independently deployable service with its own database | Independent scaling and deployment, team autonomy | Distributed transactions, network failures, service discovery, much higher operational cost |

**Decision.** EduSmart uses a **modular monolith** (Spring Boot) + **one separate Python service** for AI.

Why not microservices? Grading a quiz touches `assessment`, `recommendation`, `notification` and `analytics` data in **one transaction**. Splitting them would force distributed transactions or eventual consistency without any scaling need justifying it. Microservices solve organisational and scaling problems EduSmart does not have yet.

Why a separate Python service anyway? Because it is a genuinely different **runtime concern**: the AI ecosystem (LLM SDKs, Pydantic, Pandas/NumPy) is strongest in Python, LLM calls are slow and failure-prone (isolating them protects the backend's thread pool and lets the AI service be scaled or replaced independently), and it can be deployed with different resources/secrets (the LLM API key lives *only* in the AI container).

## 4.2 Why Spring Boot

- Mature ecosystem for exactly what EduSmart needs: REST (Spring Web MVC), security (Spring Security), persistence (Spring Data JPA / Hibernate), validation (Hibernate Validator), migrations (Flyway), docs (springdoc-openapi).
- **Convention over configuration:** auto-configuration builds a `DataSource`, `EntityManagerFactory`, Jackson `ObjectMapper`, embedded Tomcat from `application.yml` alone.
- Strong typing and compile-time checks for business rules such as grading.
- First-class testing support (`@SpringBootTest`, `@WebMvcTest`, `MockMvc`, Testcontainers).

## 4.3 Global architecture

```mermaid
flowchart LR
  subgraph Browser
    FE[React SPA<br/>TypeScript + TanStack Query]
  end
  subgraph Docker network: edusmart
    NG[nginx<br/>serves SPA, proxies /api]
    BE[Spring Boot backend<br/>:8080]
    AI[FastAPI AI service<br/>:8000]
    DB[(PostgreSQL 16)]
    FS[(uploads volume)]
  end
  LLM[[LLM provider<br/>mock / Anthropic / OpenAI-compatible]]

  FE -- HTTPS JSON + JWT --> NG
  NG -- /api/* --> BE
  BE -- JDBC / JPA --> DB
  BE -- files --> FS
  BE -- REST JSON + X-Internal-Token --> AI
  AI -- HTTPS --> LLM
```

**Arrows explained**

1. **Browser → nginx:** the browser downloads the static React bundle and sends API calls to the same origin (`/api/...`). Same origin means no CORS in production and the refresh-token cookie can be `SameSite=Strict`.
2. **nginx → backend:** reverse proxy of `/api/*` to `backend:8080` on the internal Docker network.
3. **backend → PostgreSQL:** JDBC through HikariCP pool; JPA/Hibernate maps entities; Flyway migrates the schema at startup.
4. **backend → uploads volume:** thumbnails and PDF resources are stored on disk (Docker volume), served through access-checked endpoints.
5. **backend → AI service:** synchronous REST calls (Spring `RestClient`) authenticated by a shared secret header `X-Internal-Token`. The AI service is **not** published to the host.
6. **AI service → LLM:** HTTPS call to the configured provider. The API key exists only in the AI container's environment.

The AI service has **no database access**. It receives only what the backend sends: course/lesson text for quiz generation, and anonymous aggregated scores for performance explanations.

## 4.4 Component diagram (backend modules)

```mermaid
flowchart TB
  subgraph backend [com.edusmart]
    auth --> user
    auth --> security
    course --> user
    module --> course
    lesson --> module
    enrollment --> course
    progress --> enrollment
    progress --> lesson
    assessment --> course
    assessment --> enrollment
    assessment --> recommendation
    recommendation --> assessment_data[(skills, attempts)]
    recommendation --> lesson
    analytics --> enrollment
    analytics --> assessment
    ai --> assessment
    ai --> course
    notification
    enrollment --> notification
    assessment --> notification
    recommendation --> notification
    common
    config
    storage
  end
```

| Package | Responsibility |
|---|---|
| `config` | OpenAPI, CORS, Jackson, scheduling, `RestClient` for AI, data seeding (demo profile) |
| `security` | JWT service, authentication filter, `SecurityConfig`, `CurrentUser` helper, ownership guard |
| `auth` | Register, login, refresh, logout, `/me` |
| `user` | `User`, `Role`, profiles, admin user management, profile updates, platform settings |
| `course` | Courses, categories, prerequisites, publication, catalog search |
| `module` | Modules of a course |
| `lesson` | Lessons, learning resources, learning objectives |
| `enrollment` | Enrollments |
| `progress` | Lesson progress, time tracking, course completion |
| `assessment` | Quizzes, questions, options, attempts, grading, manual review |
| `analytics` | Student, teacher, admin dashboards |
| `recommendation` | Skill model, recommendation engine, learning paths |
| `notification` | In-app notifications, inactivity reminders |
| `ai` | Client of the Python service, AI quiz generation workflow, performance explanation |
| `storage` | File storage abstraction for uploads |
| `common` | Exceptions, error model, `PageResponse`, base classes |

Each business package follows the same internal layering: `XxxController` → `XxxService` → `XxxRepository` → `Xxx` entity, with `dto` records and a `XxxMapper`.

## 4.5 Communication diagram (quiz submission)

```mermaid
sequenceDiagram
  participant UI as React (QuizPlayerPage)
  participant C as AttemptController
  participant S as AttemptService
  participant G as GradingService
  participant K as SkillService
  participant R as RecommendationService
  participant N as NotificationService
  participant DB as PostgreSQL
  UI->>C: POST /api/attempts/42/submit {answers}
  C->>S: submit(42, answers, currentUser)
  S->>DB: load attempt (ownership check)
  S->>G: grade(attempt, answers)
  G-->>S: graded answers + score
  S->>DB: save answers + attempt
  S->>K: updateFromAttempt(attempt)
  K->>DB: upsert student_skills
  S->>R: regenerate(student, course)
  R->>DB: supersede old, insert new recommendations
  S->>N: notify(QUIZ_RESULT)
  S-->>C: AttemptResultDto
  C-->>UI: 200 JSON
```

All steps run in **one database transaction** (`@Transactional` on `AttemptService.submit`): either the attempt, the skills, the recommendations and the notification are all saved, or none.

## 4.6 Data flow diagram

```mermaid
flowchart LR
  T[Teacher] -- course, lessons, objectives, quizzes --> CM[Content & Assessment modules]
  CM --> D1[(courses / lessons / quizzes)]
  S[Student] -- answers --> AS[Grading]
  D1 -- answer key --> AS
  AS --> D2[(quiz_attempts / student_answers)]
  D2 --> SK[Skill model]
  SK --> D3[(student_skills)]
  D3 --> RE[Recommendation engine]
  D1 -- lessons per objective, prerequisites --> RE
  RE --> D4[(learning_paths / recommendations)]
  D2 & D3 & D4 --> AN[Analytics]
  AN --> S & T
  D3 -- aggregated, anonymous --> AIS[AI service]
  AIS -- explanation --> S
  T -- topic, lesson text --> AIS
  AIS -- draft questions --> CM
```

## 4.7 REST communication and API contracts

- Resource-oriented URLs, JSON bodies, standard HTTP status codes (`200`, `201`, `204`, `400`, `401`, `403`, `404`, `409`, `502`).
- **Role-prefixed URL spaces** make authorisation readable at the routing level:
  - `/api/auth/**` — public (except `/me` and `/logout`)
  - `/api/admin/**` — `ADMIN` only
  - `/api/teacher/**` — `TEACHER` or `ADMIN`
  - `/api/me/**`, `/api/courses/{id}/enroll`, `/api/quizzes/**`, `/api/attempts/**` — authenticated users, with fine-grained checks in services
- **Uniform error contract** (`common.ApiError`):

```json
{
  "timestamp": "2026-12-14T10:15:30Z",
  "status": 409,
  "error": "Conflict",
  "message": "You have already enrolled in this course",
  "path": "/api/courses/3/enroll",
  "fieldErrors": []
}
```

- **Uniform pagination** (`common.PageResponse<T>`): `{ "content": [...], "page": 0, "size": 12, "totalElements": 31, "totalPages": 3 }`.
- The full contract is generated by springdoc at `/v3/api-docs` and browsable at `/swagger-ui.html`; a curated list is in `docs/API_DOCUMENTATION.md`.

## 4.8 Separation of concerns

| Concern | Where it lives | Never in |
|---|---|---|
| HTTP mapping, status codes | Controllers | Services |
| Business rules (ownership, grading, publication rules) | Services | Controllers, entities' getters |
| Persistence queries | Repositories | Controllers |
| Wire format | DTO records | Entities (never serialised directly) |
| Prompting and LLM parsing | Python AI service | Spring backend |
| Authentication and authorisation | Spring backend | Python AI service |

## 4.9 Dependency Injection

Spring creates and wires the objects (beans). EduSmart uses **constructor injection** exclusively (fields `private final`, one constructor):

```java
@Service
public class EnrollmentService {
    private final EnrollmentRepository enrollments;
    private final CourseRepository courses;
    private final NotificationService notifications;

    public EnrollmentService(EnrollmentRepository enrollments, CourseRepository courses,
                             NotificationService notifications) {
        this.enrollments = enrollments;
        this.courses = courses;
        this.notifications = notifications;
    }
}
```

Benefits: dependencies are explicit, immutable, and unit tests can pass Mockito mocks to the constructor without Spring.

## 4.10 DTOs

A **DTO (Data Transfer Object)** is the shape of data on the wire. EduSmart never returns JPA entities from controllers because:
1. **Security:** `User` contains `passwordHash`; `AnswerOption` contains `correct`. A DTO decides explicitly what leaves the server.
2. **Stability:** the DB schema can change without breaking the API.
3. **Performance:** avoids lazy-loading surprises during JSON serialisation.

DTOs are Java `record`s, for example `QuizDeliveryDto`, `DeliveredQuestionDto(Long id, QuestionType type, String statement, BigDecimal points, List<DeliveredOptionDto> options)` and `DeliveredOptionDto(Long id, String text)` — note: **no** `correct` field exists in the delivery types.

## 4.11 Security architecture (overview — detailed in Chapter 7)

```mermaid
flowchart LR
  R[Request] --> F1[CorsFilter]
  F1 --> F2[JwtAuthenticationFilter<br/>validates Bearer token]
  F2 --> F3[AuthorizationFilter<br/>URL rules by role]
  F3 --> C[Controller]
  C --> M["@PreAuthorize (method rules)"]
  M --> S[Service<br/>ownership checks]
```

Three layers of defence: **URL rules** (role per URL space), **method security** (`@PreAuthorize`), **ownership checks** in services (a teacher owns the course, a student owns the attempt).

---

# Chapter 5 — Database Design with PostgreSQL

## 5.1 Why PostgreSQL
- ACID transactions — required by grading (attempt + answers + skills + recommendations atomically).
- Rich constraints: `CHECK`, partial unique indexes (`ux_attempts_one_in_progress`), expression indexes (`lower(email)`).
- Excellent aggregate and window functions for analytics.
- Open source, standard in Docker.

## 5.2 Design principles
- **Third normal form**: each fact stored once (e.g. a course's teacher is `courses.teacher_id`, not copied into lessons).
- **Surrogate keys**: `BIGINT GENERATED ALWAYS AS IDENTITY` everywhere.
- **Status as constrained `VARCHAR`** (`CHECK (status IN (...))`), mapped with `@Enumerated(EnumType.STRING)` — readable in SQL and safe to reorder in Java.
- **`TIMESTAMPTZ`** for all instants.
- **Cascade rules chosen per relationship**: deleting a course cascades to its modules, lessons, quizzes; deleting an objective sets `questions.learning_objective_id` to `NULL` (the question survives).
- **One deliberate denormalisation**: `enrollments.progress_percent` is a cached value, recomputed by `ProgressService` on every lesson completion, so the catalog and dashboards do not count lessons on every read.
- **Schema owned by Flyway** (`backend/src/main/resources/db/migration`), Hibernate in `validate` mode: Hibernate checks that entities match the schema but never modifies it.

## 5.3 Entity–Relationship Diagram

```mermaid
erDiagram
  roles ||--o{ users : has
  users ||--o| student_profiles : "student profile"
  users ||--o| teacher_profiles : "teacher profile"
  users ||--o{ refresh_tokens : owns
  users ||--o{ courses : teaches
  course_categories ||--o{ courses : classifies
  courses ||--o{ course_prerequisites : requires
  courses ||--o{ modules : contains
  modules ||--o{ lessons : contains
  lessons ||--o{ learning_resources : has
  courses ||--o{ learning_objectives : defines
  lessons }o--o{ learning_objectives : "lesson_objectives"
  learning_objectives ||--o{ objective_prerequisites : requires
  users ||--o{ enrollments : enrolls
  courses ||--o{ enrollments : has
  users ||--o{ lesson_progress : tracks
  lessons ||--o{ lesson_progress : tracked
  courses ||--o{ quizzes : has
  quizzes ||--o{ questions : contains
  learning_objectives ||--o{ questions : assesses
  questions ||--o{ answer_options : has
  quizzes ||--o{ quiz_attempts : attempted
  users ||--o{ quiz_attempts : makes
  quiz_attempts ||--o{ student_answers : contains
  questions ||--o{ student_answers : answered
  student_answers }o--o{ answer_options : "student_answer_selections"
  users ||--o{ student_skills : has
  learning_objectives ||--o{ student_skills : measured
  users ||--o{ learning_paths : follows
  courses ||--o{ learning_paths : for
  learning_paths ||--o{ recommendations : ranks
  users ||--o{ ai_quiz_generations : requests
  ai_quiz_generations |o--o| quizzes : produces
  users ||--o{ notifications : receives
```

## 5.4 Entities

The table below lists each required entity, its table, purpose and key constraints. Data types are those of the SQL schema in §5.6.

| Entity (Java) | Table | Purpose | PK / FKs | Notable constraints |
|---|---|---|---|---|
| `Role` | `roles` | The three roles | `id` | `name` unique |
| `User` | `users` | Account: credentials, names, role, enabled flag | `id`; `role_id → roles` | unique `lower(email)` |
| `StudentProfile` | `student_profiles` | Student-specific info (bio, education level, goal) | `user_id` (PK = FK, 1-1 shared key) | cascade on user delete |
| `TeacherProfile` | `teacher_profiles` | Teacher-specific info (bio, expertise, website) | `user_id` (PK = FK) | cascade |
| `RefreshToken` | `refresh_tokens` | Hash of an issued refresh token | `id`; `user_id` | `token_hash` unique |
| `PlatformSetting` | `platform_settings` | Admin-editable key/value settings | `setting_key` | — |
| `CourseCategory` | `course_categories` | Catalog categories | `id` | `name`, `slug` unique |
| `Course` | `courses` | A course | `id`; `teacher_id → users`, `category_id → course_categories` | `difficulty`, `status` checks |
| (join) | `course_prerequisites` | Course requires course | composite PK | no self reference |
| `Module` (`CourseModule` in Java¹) | `modules` | Section of a course | `id`; `course_id` | ordered by `position` |
| `Lesson` | `lessons` | Teaching unit | `id`; `module_id` | `estimated_minutes` 1..600 |
| `LearningResource` | `learning_resources` | PDF / link / video | `id`; `lesson_id` | PDF ⇒ `file_path`, else `url` |
| `LearningObjective` | `learning_objectives` | Measurable objective of a course | `id`; `course_id` | unique (`course_id`,`code`) |
| (join) | `lesson_objectives` | Which lessons teach an objective | composite PK | — |
| (join) | `objective_prerequisites` | Objective requires objective | composite PK | no self reference |
| `Enrollment` | `enrollments` | Student ↔ course | `id`; `student_id`, `course_id` | unique pair; progress 0..100 |
| `LessonProgress` | `lesson_progress` | Per-student lesson state + time | `id`; `student_id`, `lesson_id` | unique pair |
| `Quiz` | `quizzes` | Assessment configuration | `id`; `course_id`, optional `module_id`, `lesson_id` | passing 0..100, attempts 1..20 |
| `Question` | `questions` | A question | `id`; `quiz_id`, `learning_objective_id` | type check, `points > 0` |
| `AnswerOption` | `answer_options` | Choice or accepted short answer | `id`; `question_id` | — |
| `QuizAttempt` | `quiz_attempts` | One try of a quiz by a student | `id`; `quiz_id`, `student_id` | unique (`quiz`,`student`,`attempt_number`); **one `IN_PROGRESS` per student & quiz** (partial unique index) |
| `StudentAnswer` | `student_answers` | Answer to one question in an attempt | `id`; `attempt_id`, `question_id` | unique pair |
| (join) | `student_answer_selections` | Options selected | composite PK | — |
| `StudentSkill` | `student_skills` | Mastery of an objective by a student | `id`; `student_id`, `objective_id` | mastery 0..1, unique pair |
| `LearningPath` | `learning_paths` | Current path for a student in a course | `id`; `student_id`, `course_id` | unique pair |
| `Recommendation` | `recommendations` | One recommended activity | `id`; student, course, path, objective, lesson, quiz | type, priority, status checks |
| `AIQuizGeneration` (`AiQuizGeneration` in Java) | `ai_quiz_generations` | Audit of each AI generation request | `id`; teacher, course, quiz | status check, count 1..20 |
| `Notification` | `notifications` | In-app message | `id`; `user_id` | `read_at NULL` = unread |

¹ `Module` clashes with `java.lang.Module`, so the Java class is named `CourseModule` and mapped to table `modules`.

## 5.5 Important relationships explained

- **One teacher creates multiple courses** — `courses.teacher_id → users.id` (many-to-one). The JPA side: `@ManyToOne(fetch = LAZY) User teacher` in `Course`. We do not map the inverse collection on `User` (it would be large and is never needed).
- **One course contains multiple modules, one module multiple lessons** — `modules.course_id`, `lessons.module_id`, both `ON DELETE CASCADE`. JPA: `@OneToMany(mappedBy = "course", cascade = ALL, orphanRemoval = true) @OrderBy("position")` in `Course`.
- **One student can enroll in multiple courses** — the `enrollments` table is a many-to-many *with attributes* (status, progress, dates), therefore it is a real entity, not a `@ManyToMany`.
- **One quiz contains multiple questions** — `questions.quiz_id`, cascade.
- **One student can make multiple quiz attempts** — `quiz_attempts` with `attempt_number`, unique (`quiz_id`, `student_id`, `attempt_number`). The partial unique index `ux_attempts_one_in_progress` guarantees **at the database level** that two concurrent "start attempt" requests cannot both create an unfinished attempt.
- **One student has multiple recommendations** — `recommendations.student_id`, grouped by `learning_path_id`.

## 5.6 How progress and quiz results are stored

- **Progress:** one `lesson_progress` row per (student, lesson) holding `completed`, `completed_at`, `time_spent_seconds`. The course-level percentage is cached in `enrollments.progress_percent`.
- **Quiz results:** one `quiz_attempts` row per attempt (status, timestamps, `earned_points`, `max_points`, `score_percent`, `passed`, `late`); one `student_answers` row per question answered (text answer, `grading_status`, `awarded_points`, `correct`, teacher `feedback`); selected options in `student_answer_selections`. Because each question carries `learning_objective_id`, scores per objective are obtained with a join — this is what feeds `student_skills`.

## 5.7 SQL schema (the real Flyway migration `V1__init.sql`)

```sql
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
```

The second (and last) migration adds the rotation flag used by the refresh-token grace window (Chapter 7.5):

```sql
-- A token revoked by rotation (replaced by a new one) gets a 30 s grace window for concurrent
-- refreshes from two tabs. A token revoked by logout or by reuse detection must never be accepted
-- again: the flag tells the two cases apart.
ALTER TABLE refresh_tokens ADD COLUMN rotated BOOLEAN NOT NULL DEFAULT FALSE;
```

## 5.8 JPA entities (example)

```java
@Entity
@Table(name = "quiz_attempts")
public class QuizAttempt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id")
    private Quiz quiz;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id")
    private User student;

    private int attemptNumber;

    @Enumerated(EnumType.STRING)
    private AttemptStatus status = AttemptStatus.IN_PROGRESS;

    private Instant startedAt;
    private Instant expiresAt;
    private Instant submittedAt;
    private boolean late;
    private BigDecimal earnedPoints;
    private BigDecimal maxPoints;
    private BigDecimal scorePercent;
    private Boolean passed;

    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StudentAnswer> answers = new ArrayList<>();
    // getters/setters …
}
```

Key choices: `FetchType.LAZY` on every `@ManyToOne` (avoid loading the whole graph), `EnumType.STRING`, `BigDecimal` for scores (exact decimal arithmetic, no `0.1 + 0.2` surprises), `Instant` for `TIMESTAMPTZ`.

## 5.9 Repositories (example)

```java
public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {
    Optional<QuizAttempt> findByIdAndStudentId(Long id, Long studentId);   // ownership in the query
    int countByQuizIdAndStudentId(Long quizId, Long studentId);
    Optional<QuizAttempt> findFirstByQuizIdAndStudentIdAndStatus(Long quizId, Long studentId, AttemptStatus status);
    Page<QuizAttempt> findByStudentIdAndStatusNotOrderBySubmittedAtDesc(Long studentId, AttemptStatus s, Pageable p);
}
```

`findByIdAndStudentId` is a key security pattern: the student's id is part of the query, so another student's attempt simply "does not exist" (404) — no information leak.

## 5.10 Indexes

| Index | Serves |
|---|---|
| `ux_users_email_lower` | Login lookup, case-insensitive uniqueness |
| `ix_courses_catalog (status, category_id, difficulty)` | Catalog filters |
| `ix_modules_course`, `ix_lessons_module` (with `position`) | Ordered course structure |
| `ix_attempts_student (student_id, submitted_at DESC)` | "My recent results" |
| `ux_attempts_one_in_progress` (partial) | Concurrency guarantee |
| `ix_student_answers_pending` (partial) | Teacher's manual-grading queue |
| `ix_notifications_unread` (partial) | Unread badge count |
| `ix_recommendations_student` | Learning path page |

## 5.11 Data integrity rules (summary)
1. Email unique case-insensitively.
2. Status/type columns limited by `CHECK`.
3. Percentages and mastery bounded (`0..100`, `0..1`).
4. A PDF resource must have a stored file; a link must have a URL.
5. No self-prerequisite (course or objective).
6. One enrollment per student per course; one progress row per student per lesson; one skill row per student per objective.
7. One unfinished attempt per student per quiz.
8. Rules that need context (owner, publication preconditions, attempt limits) are enforced in services, inside transactions.

---

# Chapter 6 — Spring Boot Backend

## 6.1 Spring Framework vs Spring Boot
- **Spring Framework** provides the core: an **IoC container** (creates and wires objects), AOP, transactions, Web MVC, data access abstractions.
- **Spring Boot** sits on top: **auto-configuration** (beans created from the classpath + `application.yml`), **starters** (curated dependency sets such as `spring-boot-starter-web`), an embedded server (Tomcat), production features (Actuator). You run `java -jar app.jar`; no external application server.

## 6.2 Inversion of Control and Dependency Injection
- **IoC:** your code does not create its collaborators (`new EnrollmentRepository()`); the container does and *gives* them to you. Control of object creation is inverted.
- **DI:** the mechanism by which the container gives dependencies (constructor, setter or field). EduSmart uses constructor injection only (see 4.9).
- **Bean scopes:** all EduSmart services are singletons (one instance shared by all requests) — therefore they must be **stateless**: no request data in fields.

## 6.3 Layers and responsibilities

```
HTTP ─► Controller ─► Service ─► Repository ─► Database
          │  DTOs        │ Entities   │ JPQL/SQL
          │ validation   │ rules,     │
          │ status codes │ @Transactional
```

| Layer | Annotation | Does | Does not |
|---|---|---|---|
| Controller | `@RestController` | Maps URLs, deserialises/validates DTOs (`@Valid`), returns DTOs and status codes | Contain business rules or call repositories directly |
| Service | `@Service` | Business rules, ownership checks, transactions, orchestration of other services | Know about HTTP |
| Repository | `interface … extends JpaRepository` | Queries | Business rules |
| Entity | `@Entity` | Map a table | Leave the backend as JSON |
| DTO | `record` | Wire format | Hold behaviour |
| Mapper | `@Component XxxMapper` | Entity → DTO conversion | Load data |

EduSmart writes **mappers by hand** (small classes with `toDto(...)` methods) instead of MapStruct: they are explicit, debuggable, and show clearly which fields are exposed — important for the answer-key rule.

## 6.4 Example: the enrollment flow through the layers

```java
@RestController
@RequestMapping("/api")
public class EnrollmentController {
    private final EnrollmentService service;
    // constructor …

    @PostMapping("/courses/{courseId}/enroll")
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentDto enroll(@PathVariable Long courseId, @AuthenticationPrincipal AuthUser user) {
        return service.enroll(courseId, user.id());
    }
}
```

```java
@Service
public class EnrollmentService {
    @Transactional
    public EnrollmentDto enroll(Long courseId, Long studentId) {
        Course course = courses.findById(courseId)
            .filter(c -> c.getStatus() == CourseStatus.PUBLISHED)
            .orElseThrow(() -> new NotFoundException("Course not found"));
        Enrollment e = enrollments.findByStudentIdAndCourseId(studentId, courseId).orElse(null);
        if (e != null && e.getStatus() != EnrollmentStatus.DROPPED) {
            throw new ConflictException("You have already enrolled in this course");
        }
        // create or re-activate, then notify student and teacher …
    }
}
```

## 6.5 Spring Data JPA and Hibernate
- **JPA** (Jakarta Persistence API) is a *specification*: annotations (`@Entity`, `@ManyToOne`) and the `EntityManager` API.
- **Hibernate** is the *implementation* used by Spring Boot: it generates SQL, manages the **persistence context** (first-level cache + dirty checking — modify a managed entity inside a transaction and Hibernate issues the `UPDATE` at commit, no `save()` needed).
- **Spring Data JPA** generates repository implementations from interfaces: derived queries (`findByStudentIdAndCourseId`), `@Query` with JPQL or native SQL, paging (`Pageable`), projections (interface or record).
- **N+1 problem:** loading 20 courses then touching `course.getTeacher()` for each triggers 20 extra queries. EduSmart uses `@EntityGraph(attributePaths = {"teacher", "category"})` on catalog queries and aggregate queries for dashboards.
- `spring.jpa.open-in-view=false`: lazy loading outside services fails fast instead of silently running queries during JSON serialisation.

## 6.6 Bean Validation

```java
public record CreateCourseRequest(
    @NotBlank @Size(max = 200) String title,
    @NotBlank @Size(max = 500) String summary,
    @Size(max = 20000) String description,
    Long categoryId,
    @NotNull CourseDifficulty difficulty,
    List<Long> prerequisiteIds) {}
```

`@Valid` on the controller parameter triggers validation; violations become a `400` with `fieldErrors`. Cross-field and data-dependent rules (e.g. "a SINGLE_CHOICE question has exactly one correct option") live in services/validators (`QuestionValidator`), because they need more than one field.

## 6.7 Global exception handling

`common.GlobalExceptionHandler` (`@RestControllerAdvice`) maps exceptions to the uniform `ApiError`:

| Exception | Status |
|---|---|
| `MethodArgumentNotValidException` | 400 + `fieldErrors` |
| `BadRequestException` (business validation) | 400 |
| `UnauthorizedException`, bad credentials | 401 |
| `AccessDeniedException`, `ForbiddenException` | 403 |
| `NotFoundException` | 404 |
| `ConflictException`, `DataIntegrityViolationException` | 409 |
| `AiServiceException` | 502 |
| any other `Exception` | 500 (generic message, stack trace only in logs) |

## 6.8 Pagination and sorting
Controllers accept `page`, `size`, `sort` and build a `PageRequest`. Sorting uses a **whitelist** (`newest`, `title`, `popular`) mapped to real properties, so clients cannot sort on arbitrary (possibly sensitive or unindexed) columns. Responses are wrapped in `PageResponse<T>`. Page size is capped (max 100).

## 6.9 Transactions
- `@Transactional` on service methods that write; `@Transactional(readOnly = true)` on read methods (Hibernate skips dirty checking, the driver can optimise).
- Default propagation `REQUIRED`: when `AttemptService.submit` calls `SkillService.updateFromAttempt` and `RecommendationService.regenerate`, they join the **same** transaction — atomic grading.
- Rollback on unchecked exceptions (all EduSmart business exceptions extend `RuntimeException`).
- **The AI call is deliberately *not* inside a database transaction**: `AiQuizService` records the generation (short transaction), calls the AI service (may take 10–60 s), then persists the quiz in a second short transaction. Holding a DB connection during a slow HTTP call would exhaust the connection pool.

## 6.10 Swagger / OpenAPI
`springdoc-openapi-starter-webmvc-ui` scans controllers and DTOs and exposes the OpenAPI 3 document at `/v3/api-docs` and an interactive UI at `/swagger-ui.html`, with a "bearer-jwt" security scheme so you can click *Authorize* and paste an access token. It is enabled by `API_DOCS_ENABLED=true` (default in development, disabled by default in Docker).

## 6.11 Configuration
`application.yml` uses environment variables with defaults: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_ACCESS_TTL_MINUTES`, `JWT_REFRESH_TTL_DAYS`, `AI_SERVICE_URL`, `AI_INTERNAL_TOKEN`, `UPLOAD_DIR`, `CORS_ALLOWED_ORIGINS`, `COOKIE_SECURE`, `APP_SEED_DEMO`. Configuration is bound to typed `@ConfigurationProperties` records (`JwtProperties`, `AiProperties`, `StorageProperties`).

---

# Chapter 7 — Spring Security and Authentication

## 7.1 Authentication vs authorisation
- **Authentication** answers *who are you?* — EduSmart: email + password at login, then a signed JWT on each request.
- **Authorisation** answers *what are you allowed to do?* — role rules (`ADMIN`, `TEACHER`, `STUDENT`) and ownership rules.

## 7.2 Spring Security in one picture
Spring Security is a chain of servlet **filters** in front of the controllers. EduSmart's `SecurityConfig` builds a `SecurityFilterChain`:

```java
http
  .csrf(csrf -> csrf.disable())                       // stateless API, no session cookie used for auth
  .cors(Customizer.withDefaults())
  .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
  .authorizeHttpRequests(auth -> auth
      .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login",
                       "/api/auth/refresh", "/api/auth/logout").permitAll()
      .requestMatchers(HttpMethod.GET, "/api/courses", "/api/courses/*", "/api/categories",
                       "/api/files/thumbnails/**", "/api/settings/public").permitAll()
      .requestMatchers("/actuator/health", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
      .requestMatchers("/api/admin/**").hasRole("ADMIN")
      .requestMatchers("/api/teacher/**").hasAnyRole("TEACHER", "ADMIN")
      .anyRequest().authenticated())
  .exceptionHandling(e -> e.authenticationEntryPoint(restEntryPoint)   // 401 JSON
                           .accessDeniedHandler(restAccessDenied))     // 403 JSON
  .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
```

**Why is CSRF disabled?** CSRF attacks abuse credentials the browser sends automatically (cookies). EduSmart's API authenticates with an `Authorization: Bearer` header the browser never adds by itself. The only cookie is the refresh token, which is `SameSite=Strict`, `HttpOnly`, scoped to `/api/auth`, and the refresh endpoint only returns a new access token in the response body (which a cross-site attacker cannot read).

## 7.3 Password hashing with BCrypt
- Never store passwords, store a **hash**. A fast hash (SHA-256) can be brute-forced at billions/second on a GPU. **BCrypt** is deliberately slow (cost factor 10 = 2¹⁰ rounds) and **salted** (a random salt is embedded in each hash, so equal passwords give different hashes and rainbow tables are useless).
- `PasswordEncoder encoder = new BCryptPasswordEncoder();` — `encoder.encode(raw)` at registration, `encoder.matches(raw, hash)` at login.
- Login returns the **same** error for "unknown email" and "wrong password" (`Invalid email or password`) to avoid user enumeration.

## 7.4 JWT
A **JSON Web Token** is `base64url(header).base64url(payload).base64url(signature)`.

```json
// header
{ "alg": "HS256", "typ": "JWT" }
// payload (claims)
{ "sub": "17", "email": "sara@example.com", "role": "STUDENT", "iat": 1765700000, "exp": 1765700900 }
```

The signature is `HMAC-SHA256(header.payload, JWT_SECRET)`. Anyone can *read* the payload (it is only encoded), but nobody can *modify* it without the secret: the server recomputes the signature and rejects tampered or expired tokens. Therefore **no secret data in claims**.

`JwtService` uses the `jjwt` library: `generateAccessToken(User)`, `parse(String token)`. `JwtAuthenticationFilter` (a `OncePerRequestFilter`):
1. reads `Authorization: Bearer <token>`;
2. parses and verifies it (signature, expiry);
3. builds an `AuthUser(id, email, role)` principal and a `UsernamePasswordAuthenticationToken` with authority `ROLE_<role>`;
4. stores it in the `SecurityContextHolder`;
5. invalid/expired token → no authentication → the entry point returns `401`.

The filter does **not** hit the database on each request (stateless). Trade-off: disabling a user takes effect when their access token expires (≤ 15 min) — refresh is refused immediately because `AuthService.refresh` re-checks `enabled`.

## 7.5 Access tokens and refresh tokens

| | Access token | Refresh token |
|---|---|---|
| Format | JWT (signed, self-contained) | 256-bit random opaque string |
| Lifetime | 15 minutes | 7 days |
| Stored client-side | JavaScript memory only | `HttpOnly; SameSite=Strict; Path=/api/auth` cookie `edusmart_refresh` |
| Stored server-side | nothing | SHA-256 hash in `refresh_tokens` |
| Revocable | no (short life instead) | yes (`revoked_at`) |

**Rotation:** each `POST /api/auth/refresh` revokes the presented token and issues a new one. If a *revoked* token is presented again (sign of theft — attacker and user both hold a copy), all of the user's refresh tokens are revoked (**reuse detection**).

**Multi-tab grace:** two tabs may refresh at the same moment with the same cookie. A token revoked *by rotation* (column `rotated = true`, added by migration `V2__refresh_token_rotation_flag.sql`) less than 30 seconds ago is therefore still accepted once. A token revoked for any other reason — logout, password change, account disabled — is refused immediately: an integration test found that the first version applied the grace window to logged-out tokens too, which the `rotated` flag fixed.

**Ending sessions:** logout revokes the presented token; a password change or an admin disabling the account revokes **all** of the user's refresh tokens. An access token already issued stays valid until it expires (≤ 15 min) — the price of stateless JWTs.

Why not store the access token in `localStorage`? Any XSS could read it. In memory + `HttpOnly` refresh cookie means an XSS can still act while the page is open, but cannot exfiltrate a long-lived credential.

## 7.6 Role-Based Access Control (RBAC) and permissions matrix

| Capability | ADMIN | TEACHER | STUDENT |
|---|:---:|:---:|:---:|
| Manage users, roles, categories, settings | ✔ | | |
| Global analytics, all enrollments | ✔ | | |
| Create/edit own courses, modules, lessons, objectives | ✔¹ | ✔ (own) | |
| Create/publish quizzes, AI generator | ✔¹ | ✔ (own courses) | |
| Grade pending short answers | ✔¹ | ✔ (own courses) | |
| Course analytics | ✔ (all) | ✔ (own courses) | |
| Browse catalog | ✔ | ✔ | ✔ |
| Enroll, study, take quizzes | | | ✔ |
| Own progress, results, recommendations | | | ✔ (own only) |
| Notifications | ✔ (own) | ✔ (own) | ✔ (own) |

¹ Admins pass `/api/teacher/**` URL rules and ownership checks treat admins as owners of every course (support/moderation).

## 7.7 Method-level security
`@EnableMethodSecurity` enables `@PreAuthorize`:

```java
@PreAuthorize("hasRole('STUDENT')")
@PostMapping("/quizzes/{quizId}/attempts")
public AttemptStartDto start(...)
```

URL rules give coarse protection by area; method rules document the intent next to the code.

## 7.8 Ownership and resource permissions
Roles are not enough: a teacher must not edit *another* teacher's course; a student must not read *another* student's attempt. EduSmart's patterns:

1. **Owner guard for teacher resources** — `security.OwnershipGuard`:
```java
public Course requireOwnedCourse(Long courseId, AuthUser user) {
    Course c = courses.findById(courseId).orElseThrow(() -> new NotFoundException("Course not found"));
    if (!user.isAdmin() && !c.getTeacher().getId().equals(user.id())) {
        throw new ForbiddenException("You are not the owner of this course");
    }
    return c;
}
```
Every write on a module, lesson, objective, quiz, question walks up to its course and calls the guard.

2. **Scoped queries for student data** — `attempts.findByIdAndStudentId(id, user.id())`. Not found ⇒ `404` (we do not even confirm the attempt exists).

3. **Enrollment check for content** — `EnrollmentService.requireActiveEnrollment(studentId, courseId)` before serving lessons, resources, quizzes.

## 7.9 Practical security examples (all covered by tests — Chapter 17)
- Student calls `POST /api/teacher/courses` → `403`.
- Teacher B calls `PUT /api/teacher/courses/{courseOfA}` → `403`.
- Student A calls `GET /api/attempts/{attemptOfB}` → `404`.
- Non-enrolled student calls `GET /api/lessons/{id}` → `403`.
- Request without token on `/api/me/analytics` → `401`.
- Delivery JSON of `POST /api/quizzes/{id}/attempts` contains no `correct` or `explanation` field.

---

# Chapter 8 — React and TypeScript Frontend

## 8.1 React and TypeScript
- **React** builds UIs from **components**: functions that receive **props** and return JSX describing the UI. When **state** changes, React re-renders the component and updates the DOM efficiently.
- **TypeScript** adds static types to JavaScript. EduSmart types every API payload in `src/types/api.ts` (mirroring the backend DTOs), so a renamed field fails at compile time instead of at runtime.

## 8.2 Components, props, state

```tsx
type Props = { value: number; label: string };
export function ProgressRing({ value, label }: Props) { /* … */ }   // props
const [answers, setAnswers] = useState<Record<number, AnswerDraft>>({}); // state in QuizPlayer
```

## 8.3 Hooks
- **`useState`** — local state.
- **`useEffect`** — synchronise with something outside React (timers, subscriptions, DOM). In EduSmart: the quiz countdown timer and the lesson-time heartbeat (`setInterval` every 30 s while the document is visible, cleaned up in the effect's return function).
- **`useMemo` / `useCallback`** — memoise derived values / functions when needed.
- **Custom hooks** — `useAuth()` (`auth/AuthContext.tsx`), `useCourseDetail()`, `useEnrollments()`, `useLearningPath()`, `useEnroll()` (`hooks/queries.ts`), `useNotifications()`, `useUnreadCount()` (`hooks/notifications.ts`) and `useApiMutation()` (`hooks/mutate.ts`: invalidate + toast) encapsulate data fetching.
- **Rules of hooks:** call them at the top level of a component, never in conditions or loops.

## 8.4 Context API
`src/auth/AuthContext.tsx` provides `{ user, status, login, register, logout }` to the whole tree. Context is used for **global, rarely changing** values (current user, theme). Server data is **not** in context — that is TanStack Query's job.

## 8.5 React Router
`src/App.tsx` declares routes. Role-specific areas are nested under guard components:

```tsx
<Route element={<RequireAuth />}>
  <Route element={<AppShell />}>
    <Route element={<RequireRole roles={['STUDENT']} />}>
      <Route path="/learn" element={<MyLearningPage />} />
      <Route path="/quizzes/:quizId/play" element={<QuizPlayerPage />} />
    </Route>
    <Route element={<RequireRole roles={['TEACHER', 'ADMIN']} />}>
      <Route path="/teacher/courses" element={<TeacherCoursesPage />} />
      <Route path="/teacher/ai-quiz" element={<AiQuizGeneratorPage />} />
    </Route>
    <Route element={<RequireRole roles={['ADMIN']} />}>
      <Route path="/admin/users" element={<AdminUsersPage />} />
    </Route>
  </Route>
</Route>
```

**Protected routes are a UX feature, not security**: anyone can modify JavaScript in their browser. The real protection is the backend (Chapter 7).

## 8.6 Axios and the API client
`src/lib/api.ts` creates one Axios instance (`baseURL: '/api'`, `withCredentials: true`) with two interceptors:
1. **Request interceptor:** adds `Authorization: Bearer <accessToken>` from the in-memory token store.
2. **Response interceptor:** on `401`, calls `/auth/refresh` **once** (concurrent 401s share the same refresh promise), stores the new access token, replays the original request; if refresh fails, it calls the session-expired handler registered by `AuthContext`, which clears the user — the route guards (`auth/guards.tsx`) then redirect to `/login`.

On page reload the access token is gone (memory), so `AuthContext` calls `/auth/refresh` at startup: the `HttpOnly` cookie silently restores the session.

## 8.7 TanStack Query
Manages **server state**: caching, deduplication, background refetch, loading/error states, invalidation.

```ts
export function useEnroll() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (courseId: number) => api.post(`/courses/${courseId}/enroll`).then(r => r.data),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['enrollments'] });
      qc.invalidateQueries({ queryKey: ['notifications'] });
    },
  });
}
```

Query keys (`['courses', filters]`) identify cache entries; mutations invalidate the keys they affect.

## 8.8 Forms and validation
Forms use controlled inputs with a small validation function per form and display server `fieldErrors` returned by the backend next to the matching input. Client validation is for user comfort; the backend validates again (never trust the client).

## 8.9 Reusable components, Tailwind CSS and shadcn/ui
- **Tailwind CSS v4**: utility classes (`flex gap-4 rounded-xl bg-white p-6`) + design tokens defined in `src/index.css` with `@theme` (colours `--color-navy-950: #172554`, `--color-accent: #3B82F6`, …).
- **shadcn/ui** is not a dependency but a *pattern*: components are copied into the project (`src/components/ui/button.tsx`, `card.tsx`, `dialog.tsx`, …), built on Radix primitives for accessibility and styled with Tailwind + `class-variance-authority`. You own and can modify the code.
- **Lucide React** for icons, **Recharts** for charts (`LineChart` for score trends, `BarChart` for score distributions, skill levels and daily attempts, `AreaChart` for monthly enrollments). Progress rings and the signature `MasteryBar` (graduated at the 50 % and 80 % level thresholds) are small hand-written SVG/CSS components in `components/ui/mastery.tsx`.
- **Code splitting:** every page is loaded with `React.lazy`, so a student never downloads the teacher editor; Recharts lives in its own chunk.

## 8.10 How the frontend talks to Spring Boot

```mermaid
sequenceDiagram
  participant P as CourseCatalogPage
  participant Q as TanStack Query
  participant A as Axios (lib/api.ts)
  participant V as Vite dev proxy / nginx
  participant B as Spring Boot
  P->>Q: useQuery(['courses', filters])
  Q->>A: GET /api/courses?q=java&page=0
  A->>V: + Authorization header
  V->>B: proxied to backend
  B-->>A: 200 PageResponse<CourseCardDto>
  A-->>Q: data
  Q-->>P: {data, isLoading, error}
```

In development, Vite's `server.proxy` forwards `/api` to `http://localhost:8081`; in Docker, nginx (`frontend/nginx.conf`) forwards `/api` to `backend:8081`. In both cases the browser sees a single origin.

---

# Chapter 9 — Educational Content Management

## 9.1 Content structure

```
Course (title, summary, description, category, difficulty, status, thumbnail, prerequisites)
 ├── LearningObjective* (code, title, description, prerequisites → other objectives)
 └── CourseModule* (title, description, position)
      └── Lesson* (title, Markdown content, videoUrl, estimatedMinutes, position, objectives)
           └── LearningResource* (PDF | LINK | VIDEO)
```

Learning objectives belong to the **course** (not a lesson) because one objective is usually taught in several lessons and assessed in several quizzes. The many-to-many `lesson_objectives` says *where* an objective is taught; `questions.learning_objective_id` says *where* it is assessed. This pair of links is what lets the recommendation engine answer: "the student is weak on objective X → which lessons teach X?".

## 9.2 Course creation and metadata
`POST /api/teacher/courses` with `CreateCourseRequest` (title, summary, description, categoryId, difficulty, language, prerequisiteIds). The service sets `teacher = current user`, `status = DRAFT`. Thumbnails are uploaded separately (`POST /api/teacher/courses/{id}/thumbnail`, multipart, PNG/JPEG/WebP ≤ 2 MB; the content type is checked from the file's magic bytes, not only the declared type) and stored by `storage.FileStorageService` under a random UUID name in `UPLOAD_DIR/thumbnails`. They are publicly readable at `/api/files/thumbnails/{name}` because the catalog is public.

## 9.3 Categories
Administrators manage categories (`/api/admin/categories`). Deleting a category sets `courses.category_id` to `NULL` (`ON DELETE SET NULL`), never deletes courses.

## 9.4 Module and lesson organisation
- `POST /api/teacher/courses/{courseId}/modules`, `PUT/DELETE /api/teacher/modules/{id}`
- `POST /api/teacher/modules/{moduleId}/lessons`, `PUT/DELETE /api/teacher/lessons/{id}`
- New items are appended (`position = max + 1`); `PUT /api/teacher/courses/{courseId}/modules/order` and `PUT /api/teacher/modules/{moduleId}/lessons/order` accept an ordered list of ids to reorder.
- Lesson `content` is Markdown, rendered safely on the frontend with `react-markdown` (no raw HTML → no stored XSS).

## 9.5 Learning materials
- `POST /api/teacher/lessons/{id}/resources` — JSON for `LINK`/`VIDEO` (`url` must be `http(s)`), multipart for `PDF` (≤ 20 MB, `%PDF` magic bytes checked).
- `GET /api/resources/{id}/download` — streams the PDF after checking that the user is the course owner, an admin, or an actively enrolled student.

## 9.6 Course publication
`POST /api/teacher/courses/{id}/publish`:
- owner check;
- precondition: at least one module with at least one lesson, otherwise `400 "A course needs at least one lesson before publication"`;
- `status = PUBLISHED`, `published_at = now()`.
`POST /api/teacher/courses/{id}/archive` hides it from the catalog while enrolled students keep access.
`DELETE /api/teacher/courses/{id}` only for `DRAFT` (`409` otherwise) — a published course may have student data that must not disappear.

## 9.7 Enrollment management and student access
- Enrollment rules: Chapter 3.
- **Access rule** used by `LessonService`, `ResourceService`, `QuizDeliveryService`:
  `canAccessCourseContent(user, course) = user is ADMIN || user owns course || (user is STUDENT && ACTIVE or COMPLETED enrollment exists)`.
- The public course page (`GET /api/courses/{id}`) shows the *outline* (module and lesson titles, durations) but not lesson content.

## 9.8 Lesson completion tracking

```java
@Transactional
public CourseProgressDto completeLesson(Long lessonId, Long studentId) {
    Lesson lesson = lessons.findById(lessonId).orElseThrow(...);
    Course course = lesson.getModule().getCourse();
    Enrollment enrollment = enrollmentService.requireActiveEnrollment(studentId, course.getId());
    LessonProgress p = progress.findByStudentIdAndLessonId(studentId, lessonId)
        .orElseGet(() -> LessonProgress.start(student, lesson));
    if (!p.isCompleted()) { p.setCompleted(true); p.setCompletedAt(Instant.now()); }
    progress.save(p);
    recomputeProgress(enrollment);       // completed / total * 100, COMPLETED at 100 %
    enrollment.touch();                  // last_activity_at = now
    return toDto(enrollment);
}
```

Completion is idempotent: completing twice changes nothing. Lessons added after a student completed a course lower the percentage again, but a `COMPLETED` enrollment keeps its `completed_at` (history is not rewritten).

---

# Chapter 10 — Assessment and Quiz Engine

## 10.1 Quiz architecture

```mermaid
classDiagram
  Quiz "1" --> "*" Question
  Question "1" --> "*" AnswerOption
  Question "*" --> "0..1" LearningObjective
  Quiz "1" --> "*" QuizAttempt
  QuizAttempt "1" --> "*" StudentAnswer
  StudentAnswer "*" --> "*" AnswerOption : selected
  class Quiz { kind; difficulty; status; source; durationMinutes; passingScore; maxAttempts; showAnswersAfterSubmit; shuffleQuestions }
  class Question { type; statement; explanation; difficulty; points; position }
  class AnswerOption { text; correct; position }
  class QuizAttempt { attemptNumber; status; startedAt; expiresAt; submittedAt; late; earnedPoints; maxPoints; scorePercent; passed }
  class StudentAnswer { textAnswer; gradingStatus; awardedPoints; correct; feedback }
```

## 10.2 Question types and their validation rules (`QuestionValidator`)

| Type | Options | Correct options | Grading |
|---|---|---|---|
| `SINGLE_CHOICE` (multiple choice) | 2–8 | exactly 1 | all or nothing |
| `MULTIPLE_SELECT` | 2–8 | ≥ 1 | partial credit |
| `TRUE_FALSE` | exactly 2 ("True", "False") | exactly 1 | all or nothing |
| `SHORT_ANSWER` | 0–10 *accepted answers* | all accepted answers are `correct = true` | auto-match, else manual review |

## 10.3 Assessment rules
- **Duration** (`duration_minutes`, optional): at start, `expires_at = started_at + duration`. The frontend shows a countdown and auto-submits at 0. The server accepts submissions until `expires_at + 30 s` (network grace); later submissions are still graded but flagged `late = true` — the teacher sees it. (Rejecting them entirely would lose a student's work because of a slow network; flagging keeps integrity visible.)
- **Passing score** (`passing_score`, 0–100 %): `passed = score_percent ≥ passing_score`.
- **Attempt limit** (`max_attempts`): checked at start: `count(attempts) < max_attempts`, else `409`.
- **Resume:** if an `IN_PROGRESS` attempt exists and is not expired, *start* returns it instead of creating a new one (the partial unique index guarantees there is at most one).
- **Publication preconditions:** at least one question; every question valid; then `status = PUBLISHED` and all actively enrolled students get a `NEW_ASSESSMENT` notification.
- **Editing a published quiz** is blocked when it already has attempts (would corrupt history); the teacher archives it and creates a new one.

## 10.4 Lifecycle

1. **Teacher creates a quiz** — `POST /api/teacher/courses/{courseId}/quizzes` → `DRAFT`, `source = MANUAL`.
2. **Teacher adds questions** — `POST /api/teacher/quizzes/{id}/questions` with options; validated by `QuestionValidator`.
3. **Student starts an attempt** — `POST /api/quizzes/{id}/attempts` → `AttemptStartDto { attemptId, expiresAt, quiz: QuizDeliveryDto }`. **No `correct`, no `explanation`** in the payload; options are returned in stored order (or shuffled per attempt when `shuffle_questions`).
4. **Student submits** — `POST /api/attempts/{id}/submit` with `[{questionId, selectedOptionIds[], textAnswer}]`.
5. **Backend validates answers** — attempt belongs to the student and is `IN_PROGRESS`; each `questionId` belongs to the quiz; each `selectedOptionId` belongs to its question (otherwise `400` — prevents probing other questions' option ids); duplicates rejected; unanswered questions are graded as wrong.
6. **Backend calculates the score** — `GradingService`.
7. **Results saved** — `student_answers`, `student_answer_selections`, attempt totals.
8. **Performance updated** — `SkillService.updateFromAttempt`, `RecommendationService.regenerate`, `QUIZ_RESULT` notification.

## 10.5 Automatic grading algorithm (`assessment.GradingService`)

Let *C* = set of correct option ids, *S* = set of selected option ids, *p* = question points.

| Type | Awarded points |
|---|---|
| SINGLE_CHOICE / TRUE_FALSE | `p` if `S == C` else `0` |
| MULTIPLE_SELECT | `p × max(0, (|S ∩ C| − |S \ C|) / |C|)` |
| SHORT_ANSWER | `p` if `normalize(text) ∈ {normalize(a) : a accepted}` else → `PENDING_REVIEW` |

`normalize` = trim, lower-case, collapse internal whitespace, strip trailing `.`, `!`, `?`. Example: `"  Polymorphism. "` matches `"polymorphism"`.

**Why this partial-credit formula for multiple select?** Without a penalty, selecting *every* option would always earn full credit. Subtracting wrong selections makes guessing pointless; the floor at 0 keeps a question from giving negative points. Example: C = {A, C}, S = {A, B}: (1 − 1)/2 = 0 points; S = {A}: 1/2 → half the points; S = {A, C, D}: (2 − 1)/2 → half.

**Score:**
```
earned   = Σ awarded_points (pending answers count 0 until graded)
max      = Σ question points
percent  = round(earned / max × 100, 2)
passed   = percent ≥ passing_score            (only when status = GRADED)
```

`BigDecimal` with `RoundingMode.HALF_UP` is used everywhere for exactness.

## 10.6 Manual correction of short answers
If at least one answer is `PENDING_REVIEW`, the attempt status is `PENDING_REVIEW`: the student sees "awaiting teacher review" for those questions and a provisional score; `passed` stays `null`.
- `GET /api/teacher/grading/pending` — pending answers of the teacher's courses (question, accepted answers, student text).
- `POST /api/teacher/grading/answers/{answerId}` `{ awardedPoints, feedback }` — `0 ≤ points ≤ question.points`; status → `MANUALLY_GRADED`; when no pending answer remains, the attempt is finalised (`GRADED`, score, `passed`), the student's skills are updated for that question's objective, recommendations regenerated, student notified.

Mastery is updated in two steps for such attempts: auto-graded questions update skills immediately; manually graded ones when graded. Each piece of evidence is counted exactly once.

## 10.7 Quiz history and review
- `GET /api/me/attempts` — paginated history.
- `GET /api/attempts/{id}` — `AttemptResultDto`: totals and per-question results. Correct options and explanations are included **only if** the attempt is no longer `IN_PROGRESS` **and** `quiz.showAnswersAfterSubmit` is `true`. For summative quizzes the student sees only which questions were right or wrong.
- `GET /api/teacher/quizzes/{id}/attempts` — teacher view of all attempts on their quiz.

## 10.8 Never exposing the answer key — defence in depth
1. **Separate DTO types** for delivery (`DeliveredOptionDto(id, text)`) — the field simply does not exist.
2. **Result DTO built conditionally** (`AttemptResultMapper`) based on status and quiz setting.
3. **Automated test** serialises the start response to JSON and asserts it contains no `"correct"` and no `"explanation"` key (`AttemptControllerIT`).
4. **Grading only server-side**: the client sends ids and text, never a score.

---

# Chapter 11 — Student Performance Analytics

## 11.1 Indicators

| Indicator | Definition | Source |
|---|---|---|
| Course completion % | completed lessons / total lessons | `enrollments.progress_percent` |
| Lessons completed | count of `lesson_progress.completed` | `lesson_progress` |
| Quiz average | mean `score_percent` of `GRADED` attempts (best attempt per quiz for the student dashboard) | `quiz_attempts` |
| Pass rate | passed graded attempts / graded attempts | `quiz_attempts` |
| Learning time | Σ `time_spent_seconds` + Σ (submitted − started) of attempts | `lesson_progress`, `quiz_attempts` |
| Attempts | count per quiz | `quiz_attempts` |
| Weak objectives | `student_skills.level = WEAK` | `student_skills` |
| Improvement over time | score of attempts ordered by `submitted_at` (trend chart) | `quiz_attempts` |
| Objective success rate (teacher) | Σ awarded / Σ possible points over all graded answers for questions of that objective | `student_answers ⋈ questions` |
| Score distribution (teacher) | number of students per score band (0–49, 50–69, 70–84, 85–100) using each student's best attempt | `quiz_attempts` |

"Learning time when available" is literal: it is only what the heartbeat recorded; no estimation is invented.

## 11.2 From answers to objective scores
For one attempt:

```sql
SELECT q.learning_objective_id,
       SUM(sa.awarded_points) AS earned,
       SUM(q.points)          AS possible
FROM student_answers sa
JOIN questions q ON q.id = sa.question_id
WHERE sa.attempt_id = :attemptId
  AND sa.grading_status <> 'PENDING_REVIEW'
  AND q.learning_objective_id IS NOT NULL
GROUP BY q.learning_objective_id;
```

`earned / possible` (0..1) is the **evidence** for that objective in this attempt; it feeds the skill model (Chapter 12).

## 11.3 Teacher: most difficult objectives

```sql
SELECT lo.id, lo.code, lo.title,
       ROUND(100.0 * SUM(sa.awarded_points) / NULLIF(SUM(q.points), 0), 1) AS success_rate,
       COUNT(DISTINCT a.student_id)                                         AS students
FROM student_answers sa
JOIN questions q            ON q.id = sa.question_id
JOIN learning_objectives lo ON lo.id = q.learning_objective_id
JOIN quiz_attempts a        ON a.id = sa.attempt_id
WHERE lo.course_id = :courseId AND sa.grading_status <> 'PENDING_REVIEW'
GROUP BY lo.id, lo.code, lo.title
ORDER BY success_rate ASC
LIMIT 5;
```

Implemented as a native `@Query` in `AnalyticsRepository` returning a Java record projection `ObjectiveDifficultyRow`.

## 11.4 Student dashboard aggregation (Java)

```java
@Transactional(readOnly = true)
public StudentDashboardDto studentDashboard(Long studentId) {
    var enrollments    = enrollmentRepo.findByStudentId(studentId);
    var graded         = attemptRepo.findGradedByStudent(studentId);          // ordered by submittedAt
    var bestPerQuiz    = graded.stream().collect(groupingBy(a -> a.getQuiz().getId(),
                           maxBy(comparing(QuizAttempt::getScorePercent))));
    BigDecimal average = average(bestPerQuiz.values());                      // null when no attempt
    long seconds       = progressRepo.sumTimeSpent(studentId) + attemptRepo.sumAttemptSeconds(studentId);
    var weak           = skillRepo.findByStudentIdAndLevel(studentId, SkillLevel.WEAK);
    var trend          = graded.stream().map(a -> new TrendPoint(a.getSubmittedAt(), a.getScorePercent(), a.getQuiz().getTitle())).toList();
    return new StudentDashboardDto(/* … */);
}
```

When a student has no attempt yet, averages are `null` and the UI shows an empty state ("Take your first quiz to see your performance") — **no placeholder numbers**.

## 11.5 Admin analytics
Counts of students, teachers, published courses, enrollments (total, active, completed), enrollments per month (last 6 months, `date_trunc('month', enrolled_at)`), attempts per day (last 14 days), top courses by enrollments.

---

# Chapter 12 — Adaptive Learning and Recommendation Engine

## 12.1 Overview
The engine is **rule-based and explainable**: every recommendation is produced by a named rule, carries a numeric score computed by a documented formula, and a sentence explaining *why*, built from the student's real data.

```mermaid
flowchart LR
  A[Graded attempt] --> B[Objective evidence<br/>earned/possible per objective]
  B --> C[Skill model update<br/>student_skills]
  C --> D[Knowledge gap analysis<br/>WEAK / DEVELOPING objectives]
  D --> E[Candidate generation<br/>5 rules]
  E --> F[Scoring & priority]
  F --> G[De-duplication & ranking<br/>top 8]
  G --> H[Learning path<br/>old PENDING → SUPERSEDED]
  H --> I[RECOMMENDATION notification<br/>if a new HIGH item appears]
```

## 12.2 Student skill modelling (`recommendation.SkillService`)
For each objective *o* with evidence *e* ∈ [0, 1] from the attempt:

```
first evidence:   mastery = e
otherwise:        mastery = 0.4 × mastery_old + 0.6 × e         (exponential moving average)
level = WEAK        if mastery < 0.50
        DEVELOPING  if 0.50 ≤ mastery < 0.80
        PROFICIENT  if mastery ≥ 0.80
```

**Why an exponential moving average?** Recent evidence matters more (the student is learning), but one lucky or unlucky quiz should not erase history. With α = 0.6, a student at 0.30 who then scores 0.90 moves to 0.66 (DEVELOPING), and a second 0.90 brings them to 0.80 (PROFICIENT). The constants live in `SkillModel` and are unit-tested.

## 12.3 Knowledge gap analysis
A **knowledge gap** is an objective with level `WEAK` or `DEVELOPING`. For each gap the engine retrieves:
- lessons teaching it (`lesson_objectives`),
- the questions the student got wrong on it in the latest attempt (for the reason text),
- its prerequisites (`objective_prerequisites`) and the student's mastery of them.

## 12.4 Rules (candidate generation)

| Rule | Condition | Recommendation |
|---|---|---|
| R1 `STUDY_PREREQUISITE` | objective *o* is a gap **and** one of its prerequisites *p* has mastery < 0.50 (or was never assessed while *o* is WEAK) | Study lesson(s) teaching *p* |
| R2 `REVIEW_LESSON` | objective *o* is a gap | Review each lesson teaching *o* |
| R3 `RETRY_QUIZ` | latest graded attempt of a published quiz is not passed **and** attempts remain | Retry that quiz |
| R4 `ADVANCED_QUIZ` | every assessed objective of the course is PROFICIENT **and** a published `HARD` quiz exists that the student has not passed (and has attempts left) | Take that quiz |
| R5 `CONTINUE_LESSON` | the course has uncompleted lessons | Continue with the next uncompleted lesson (course order) |

## 12.5 Scoring

```
score = base(type) + 60 × gap + recency
gap      = 1 − mastery   of the related objective (R1: of the prerequisite; R3: 1 − score/100; R4, R5: 0)
recency  = +10 if the objective was assessed in the attempt that triggered the regeneration
base     = STUDY_PREREQUISITE 30 · REVIEW_LESSON 20 · ADVANCED_QUIZ 25 · RETRY_QUIZ 15 · CONTINUE_LESSON 10
score is capped to [0, 100]
priority = HIGH if score ≥ 60 · MEDIUM if score ≥ 35 · LOW otherwise
```

Worked example (Sara, Chapter 1): `OOP-3` mastery 0.25, assessed in the last attempt → REVIEW_LESSON score = 20 + 60 × 0.75 + 10 = **75 → HIGH**. Quiz at 55 % → RETRY_QUIZ = 15 + 60 × 0.45 = **42 → MEDIUM**. Next lesson → 10 → **LOW**.

Why prerequisites get the highest base: if `OOP-1` is weak, reviewing `OOP-2` lessons is building on sand — remediate the foundation first.

**De-duplication:** when several rules point to the same lesson, the highest-scoring one is kept and the reasons are merged. The path keeps at most 8 items, ordered by score (ties: course order of the lesson).

## 12.6 Learning path adaptation
`RecommendationService.regenerate(studentId, courseId)`:
1. marks the student's `PENDING` recommendations for the course as `SUPERSEDED` (history kept, `COMPLETED`/`DISMISSED` untouched);
2. runs the rules on current data;
3. upserts the `learning_paths` row (`generated_at`, `summary` such as "2 knowledge gaps · next: Review Polymorphism");
4. inserts ranked recommendations.

It runs after every graded attempt and after manual grading. Students can also trigger it (`POST /api/me/courses/{courseId}/learning-path/refresh`), e.g. after completing lessons. Students update recommendation status (`PATCH /api/me/recommendations/{id}` → `COMPLETED` or `DISMISSED`). Completing a lesson automatically completes pending `REVIEW_LESSON`/`CONTINUE_LESSON` recommendations pointing to that lesson.

## 12.7 Required recommendation fields
Every `RecommendationDto` has: **activity** (`type`, `title`, link target `lessonId`/`quizId`), **reason**, **related course** (`courseId`, `courseTitle`), **related learning objective** (`objectiveCode`, `objectiveTitle`, may be null for CONTINUE_LESSON / RETRY on a quiz without objectives), **priority**, **status**, plus `score` and `rank`.

## 12.8 No invented data
If a student has no graded attempt, only R5 (`CONTINUE_LESSON`) can fire. The engine never assumes a mastery value for an objective that was never assessed (except the explicit, documented R1 case where an *assessed* objective is WEAK and its prerequisite was never assessed — then the reason says "not assessed yet").

## 12.9 Rule-based vs content-based vs ML
- **Rule-based** (implemented): transparent, debuggable, works from day one with zero training data — essential for a new platform and for trust ("why am I told to do this?").
- **Content-based** (partially present): recommendations follow content metadata (objective ↔ lesson links, difficulty). A richer version could use text similarity between lessons 🔮.
- **Collaborative filtering / Knowledge Tracing** (🔮): Bayesian Knowledge Tracing or Deep Knowledge Tracing estimate mastery probabilities from sequences of answers across many students; requires substantial data. The engine is behind the `RecommendationRule` interface, so an ML-scored rule can be added without changing callers.

## 12.10 Evaluating recommendations
Implemented measurement: recommendation status counts (completed vs dismissed). Proposed evaluation 🔮: compare mastery gain on objectives whose recommendations were completed vs not completed; A/B testing of scoring constants.

---

# Chapter 13 — LLM-Powered Educational Assistant

## 13.1 What an LLM is
A **Large Language Model** is a neural network (Transformer architecture) trained on large text corpora to predict the next **token** given the previous ones. Instruction-tuned models are further trained to follow instructions and conversational formats.

## 13.2 How LLMs generate text
Generation is a loop: the model outputs a probability distribution over the vocabulary for the next token, one token is **sampled**, appended, and the loop continues until a stop condition. The model has no database of facts — it reproduces statistical patterns, which is why it can be fluent *and* wrong.

## 13.3 Tokens and context windows
- **Token:** a sub-word unit (≈ 3–4 characters of English on average). Pricing and limits are in tokens.
- **Context window:** maximum tokens of input + output per request. EduSmart limits the lesson text sent to the model (`AI_MAX_CONTEXT_CHARS`, default 12 000 characters — truncated at a paragraph boundary) and the output (`AI_MAX_OUTPUT_TOKENS`).

## 13.4 Prompt engineering: system and user prompts
- **System prompt:** stable instructions defining role, rules and output format.
- **User prompt:** the specific task with its variables.
- Techniques used: explicit role, explicit constraints list, **output schema** described in the prompt, "use only the provided material", ask for an explanation per question (forces the model to justify the key), and validation + retry with the errors instead of relying on sampling settings.

## 13.5 Temperature
Controls sampling randomness: 0 ≈ always the most probable token (deterministic, repetitive), 1 = sample from the model's distribution. The provider interface carries a temperature (**0.4** for quiz generation, **0.3** for explanations) and the **OpenAI-compatible** provider sends it. **Current Claude models no longer accept sampling parameters**, so the Anthropic provider does not send it; it controls the depth/cost trade-off with `output_config.effort = "medium"` instead. This is why EduSmart's reliability comes from grounding, validation and retries — not from a temperature value.

## 13.6 Structured output and JSON
The model must return JSON matching a schema. EduSmart does not trust it blindly:
1. extract the JSON (tolerating code fences),
2. parse,
3. validate with **Pydantic** models (types, enums, lengths),
4. validate **semantic rules** (`validators/quiz_rules.py`): number of options per type, exactly one correct for single-choice, true/false options, objective code among the allowed list, no duplicate questions,
5. on failure, **retry** with the validation errors appended to the prompt ("Your previous answer was invalid: …"), up to `AI_MAX_RETRIES` (default 2),
6. if still invalid → error returned to Spring → `502` to the teacher with a readable message; nothing is stored except the `FAILED` generation record.

## 13.7 Hallucinations and validation
A **hallucination** is fluent but false or unsupported content. Mitigations in EduSmart:
- Ground the prompt in the **lesson content** the teacher selected.
- Require an **explanation** per question — reviewers see the reasoning.
- **Schema + rule validation** catches structural errors (not factual ones).
- **Teacher approval is mandatory**: the quiz is always created `DRAFT`, `source = AI`; the UI shows an "AI-generated — review before publishing" banner. Publishing is a separate human action. **This rule is enforced in Spring** (`AiQuizService` hard-codes `QuizStatus.DRAFT`), not trusted from the AI service.

## 13.8 Rate limiting, cost and API security
- The API key is only in the AI container's environment (`ANTHROPIC_API_KEY` or `OPENAI_API_KEY`), never in the repository, never sent to the frontend.
- Backend-side **rate limit**: at most `AI_GENERATIONS_PER_HOUR` (default 20) generations per teacher per hour, counted from `ai_quiz_generations` → `429` when exceeded.
- The AI service is reachable only from the internal Docker network and requires the `X-Internal-Token` header.
- Timeouts: backend → AI 90 s; AI → LLM 60 s per call.
- **Privacy:** the performance explanation sends only aggregated numbers and objective titles — no name, email or id.

## 13.9 AI quiz generation workflow

```mermaid
sequenceDiagram
  actor T as Teacher
  participant FE as AiQuizGeneratorPage
  participant BE as AiQuizService (Spring)
  participant AI as FastAPI /api/ai/generate-quiz
  participant L as LLM provider
  T->>FE: course, module, lesson, topic, difficulty, count, types
  FE->>BE: POST /api/teacher/ai/quiz-generations
  BE->>BE: owner check, rate limit, load lesson text + objectives
  BE->>BE: save ai_quiz_generations (PENDING)
  BE->>AI: POST generate-quiz (X-Internal-Token)
  AI->>AI: build system + user prompt
  loop up to 1 + AI_MAX_RETRIES
    AI->>L: system + user messages
    L-->>AI: text
    AI->>AI: extract JSON → Pydantic → rules
  end
  AI-->>BE: GeneratedQuiz JSON
  BE->>BE: re-validate with QuestionValidator, map objective codes → ids
  BE->>BE: create Quiz DRAFT source=AI, generation SUCCEEDED
  BE-->>FE: { generationId, quizId }
  FE->>T: open quiz editor (preview/edit/delete/regenerate)
  T->>FE: Publish
  FE->>BE: POST /api/teacher/quizzes/{id}/publish
```

Steps 1–14 of the specification map directly: (1–6) the form, (7) frontend → Spring, (8) Spring → Python, (9) prompt construction, (10) LLM output, (11) Python validation, (12) Spring validation and storage, (13) preview/edit in the standard quiz editor, (14) explicit publication.

**Regenerating one question:** `POST /api/teacher/questions/{id}/regenerate` sends the original parameters with `count = 1`, the requested type, and the statements of the other questions as `avoid_statements`; the AI service rejects duplicates; Spring replaces the question's content in place (same id and position).

## 13.10 Example system prompt (from `python-ai-service/app/prompts/quiz_generation.py`)

```text
You are an expert instructional designer who writes assessment questions for an online course.
Rules:
- Use ONLY the course material provided. If the material does not cover something, do not ask about it.
- Each question assesses exactly one learning objective from the allowed list, referenced by its code.
- Write clear, unambiguous statements. Avoid "all of the above" and "none of the above".
- SINGLE_CHOICE: 4 options, exactly one correct.
- MULTIPLE_SELECT: 4 or 5 options, at least two correct.
- TRUE_FALSE: options exactly "True" and "False", one correct.
- SHORT_ANSWER: no options; give 1 to 3 short accepted answers (a word or short phrase).
- Every question has an explanation of why the correct answer is correct.
- Respond with a single JSON object and nothing else, following this schema: { ... }
```

## 13.11 Example user prompt

```text
Course: Java Fundamentals
Lesson: Polymorphism
Topic: method overriding and dynamic dispatch
Difficulty: MEDIUM
Number of questions: 3
Allowed question types: SINGLE_CHOICE, TRUE_FALSE
Allowed learning objectives:
- OOP-3: Use polymorphism to write extensible code
Do not repeat or paraphrase these existing questions:
(none)
Course material:
"""
Polymorphism lets a variable of a parent type refer to objects of different subclasses …
"""
```

## 13.12 Example JSON response

```json
{
  "questions": [
    {
      "type": "SINGLE_CHOICE",
      "statement": "Which method implementation runs when an overridden method is called through a parent-type reference?",
      "difficulty": "MEDIUM",
      "options": [
        {"text": "The one of the object's runtime class", "correct": true},
        {"text": "The one of the reference's declared type", "correct": false},
        {"text": "The first one declared in the source file", "correct": false},
        {"text": "It is chosen randomly by the JVM", "correct": false}
      ],
      "accepted_answers": [],
      "explanation": "Java uses dynamic dispatch: the JVM selects the override of the object's actual class at runtime.",
      "objective_code": "OOP-3"
    }
  ]
}
```

The Python and FastAPI implementation is described in Chapter 14; the Spring integration is `ai.AiServiceClient` + `ai.AiQuizService`.

## 13.13 AI performance explanation (student assistant)
`GET /api/me/ai/performance-explanation?courseId=…` — Spring aggregates the student's **real** data (course title, overall average, per-objective mastery and level, recent attempt scores), sends it to `POST /api/ai/explain-performance`, and returns `{ summary, strengths[], focusAreas[], studyTips[], generatedBy }`. If the student has no graded attempt, Spring answers directly ("No assessment yet…") without calling the LLM — the model is never asked to comment on non-existent data. If the AI service is down, the student page shows the rule-based learning path anyway, with a notice that the explanation is temporarily unavailable.

---

# Chapter 14 — Python FastAPI AI Service

## 14.1 Why Python, why FastAPI
- Python: richest LLM/ML ecosystem (official SDKs, Pydantic, Pandas, NumPy).
- **FastAPI**: async web framework built on Starlette; request/response models are Pydantic classes → automatic validation, serialisation, and OpenAPI docs at `/docs`; dependency injection via `Depends`; very good performance for I/O-bound work like LLM calls.
- **Pydantic v2**: data validation using Python type hints (`Literal`, `Field(min_length=…)`, `model_validator`).

## 14.2 Structure

```
python-ai-service/
├── app/
│   ├── main.py                  # FastAPI app, routers, exception handlers, logging
│   ├── api/
│   │   ├── routes.py            # /api/ai/* endpoints
│   │   └── deps.py              # internal-token check, provider injection
│   ├── core/
│   │   ├── config.py            # Settings (pydantic-settings, env vars)
│   │   └── logging.py
│   ├── schemas/
│   │   ├── quiz.py              # GenerateQuizRequest, GeneratedQuiz, GeneratedQuestion …
│   │   └── performance.py       # ExplainPerformanceRequest/Response
│   ├── services/
│   │   ├── providers/           # LLMProvider (abstract), MockProvider, AnthropicProvider, OpenAICompatibleProvider
│   │   ├── quiz_generator.py    # prompt → call → parse → validate → retry
│   │   └── performance_explainer.py
│   ├── prompts/
│   │   ├── quiz_generation.py
│   │   └── performance.py
│   └── validators/
│       ├── json_extract.py      # extract a JSON object from model text
│       └── quiz_rules.py        # semantic rules + duplicate detection
├── tests/
├── requirements.txt / requirements-dev.txt
└── Dockerfile
```

## 14.3 Endpoints

| Method & path | Purpose |
|---|---|
| `POST /api/ai/generate-quiz` | Generate and validate questions |
| `POST /api/ai/validate-quiz` | Validate a quiz payload against the same rules (used by tests and available to the backend) |
| `POST /api/ai/explain-performance` | Explanation of aggregated performance |
| `GET /health` | Liveness + configured provider/model (never the key) |

All `/api/ai/*` endpoints require `X-Internal-Token` equal to `AI_INTERNAL_TOKEN` (compared with `hmac.compare_digest`).

## 14.4 Provider abstraction

```python
class LLMProvider(ABC):
    name: str
    model: str

    @abstractmethod
    async def complete(self, system: str, user: str, *, temperature: float, max_tokens: int,
                       task: dict | None = None) -> str: ...   # task: structured request, used only by the mock
```

- `MockProvider` (default, `AI_PROVIDER=mock`): **deterministic** — builds valid questions from the structured `task` (topic, objectives, sentences of the lesson text; four generic statements are used when there is no material) without any network call. Used for development, demos without a key, and the automated tests. Its questions are mechanically correct but pedagogically shallow: it exists to exercise the pipeline, not to replace a real model.
- `AnthropicProvider` (`AI_PROVIDER=anthropic`, `ANTHROPIC_API_KEY`, `AI_MODEL`, default model `claude-opus-5-5`): official `anthropic` SDK (`AsyncAnthropic`), `output_config.effort = "medium"`, no temperature. With `ANTHROPIC_FALLBACKS=default` (the default) it uses the server-side fallback beta so that a request declined by a safety classifier is retried on a fallback model; an empty value disables it. A remaining `refusal` stop reason is mapped to `LLMError` (→ 502).
- `OpenAICompatibleProvider` (`AI_PROVIDER=openai_compatible`, `OPENAI_BASE_URL`, `OPENAI_API_KEY`, `AI_MODEL`): any server implementing the OpenAI Chat Completions API — including **local models** served by Ollama, LM Studio or vLLM.

`get_provider()` is a cached factory reading `Settings`; tests override it with `app.dependency_overrides`.

## 14.5 Asynchronous requests
Endpoints are `async def`; provider calls are awaited (`httpx.AsyncClient` / `AsyncAnthropic`), so one worker can serve other requests (e.g. `/health`) while waiting for the LLM. Each call is wrapped in `asyncio.wait_for(..., timeout=AI_REQUEST_TIMEOUT_SECONDS)`.

## 14.6 Exception handling and error contract

| Situation | Python response | Spring maps to |
|---|---|---|
| Invalid request (Pydantic) | 422 | 502 "AI service rejected the request" (a backend bug) |
| Missing/wrong internal token | 401 | 502 |
| LLM timeout | 504 `{"error":"llm_timeout"}` | 502 "The AI provider did not answer in time" |
| LLM provider error | 502 `{"error":"llm_error"}` | 502 "The AI provider is unavailable" |
| Invalid output after retries | 422 `{"error":"invalid_llm_output","details":[...]}` | 502 "The AI produced an invalid quiz, please retry" |

## 14.7 Logging and configuration
- Logging: one line per request (endpoint, provider, model, attempt count, duration, outcome) — **never** the prompt content or the key.
- `Settings` (pydantic-settings): `AI_PROVIDER`, `AI_MODEL`, `AI_INTERNAL_TOKEN`, `AI_MAX_RETRIES`, `AI_REQUEST_TIMEOUT_SECONDS`, `AI_MAX_CONTEXT_CHARS`, `AI_MAX_OUTPUT_TOKENS`, provider keys/URLs.

## 14.8 Spring ↔ Python communication

```java
@Component
public class AiServiceClient {
    private final RestClient client;   // baseUrl = AI_SERVICE_URL, default header X-Internal-Token, timeouts

    public GeneratedQuizPayload generateQuiz(GenerateQuizPayload request) {
        try {
            return client.post().uri("/api/ai/generate-quiz").body(request)
                         .retrieve().body(GeneratedQuizPayload.class);
        } catch (RestClientResponseException e) {
            throw AiServiceException.fromStatus(e.getStatusCode().value(), e.getResponseBodyAsString());
        } catch (ResourceAccessException e) {
            throw new AiServiceException("The AI service is unreachable", e);
        }
    }
}
```

Payloads are Java records with `@JsonProperty` snake_case names matching the Pydantic models. Spring never trusts the response: `AiQuizService` validates each question again with the same `QuestionValidator` used for manual questions, drops invalid ones (and fails if none remain), and maps objective codes to ids of the **same course** (unknown codes → no objective).

---

# Chapter 15 — Notifications and User Experience

## 15.1 Architecture
Notifications are **in-app**, stored in the `notifications` table, created synchronously by `notification.NotificationService` inside the business transaction that causes them (so a rolled-back enrollment never leaves a notification behind). The frontend polls `GET /api/notifications/unread-count` every 30 seconds (TanStack Query `refetchInterval`) and loads the list when the bell menu or the Notifications page opens.

```mermaid
flowchart LR
  E[EnrollmentService] -->|ENROLLMENT| N[NotificationService]
  Q[QuizService.publish] -->|NEW_ASSESSMENT| N
  A[AttemptService / GradingReviewService] -->|QUIZ_RESULT| N
  R[RecommendationService] -->|RECOMMENDATION| N
  E -->|TEACHER_ACTIVITY| N
  A -->|TEACHER_ACTIVITY: answers to grade| N
  S[ReminderScheduler @Scheduled] -->|REMINDER| N
  N --> DB[(notifications)]
  DB --> API[/api/notifications/]
  API --> UI[Bell badge + Notifications page]
```

Why polling and not WebSockets? Notifications are not time-critical (30 s latency is fine), polling is trivial to secure with the same JWT, works through every proxy, and keeps the backend stateless. Server-Sent Events/WebSockets are a 🔮 improvement.

## 15.2 Notification types

| Type | Recipient | Trigger | Example |
|---|---|---|---|
| `ENROLLMENT` | Student | Enrollment created | "You are enrolled in Java Fundamentals" |
| `TEACHER_ACTIVITY` | Teacher | A student enrolls; short answers await grading | "Sara Benali enrolled in Java Fundamentals" |
| `NEW_ASSESSMENT` | Enrolled students | Quiz published | "New quiz available: OOP Checkpoint" |
| `QUIZ_RESULT` | Student | Attempt graded (auto or after review) | "You scored 85% on OOP Checkpoint — passed" |
| `RECOMMENDATION` | Student | Regeneration produced a new HIGH-priority item | "New priority activity: Review Polymorphism" |
| `REMINDER` | Student | Inactive ≥ `reminder.inactivity-days` (setting), at most one reminder per inactivity period | "You have not studied Java Fundamentals for 8 days" |

`link` holds the frontend route to open (`/learn/courses/3`, `/attempts/42`, …).

## 15.3 Read/unread management
- `read_at IS NULL` ⇒ unread. The partial index `ix_notifications_unread` makes the badge count cheap.
- `PATCH /api/notifications/{id}/read` — only for the owner (`findByIdAndUserId`, else 404).
- `POST /api/notifications/read-all`.
- `GET /api/notifications?unreadOnly=true&page=0`.

## 15.4 Student reminders
`notification.ReminderScheduler` runs daily at 08:00 (`@Scheduled(cron = "${app.reminders.cron:0 0 8 * * *}")`): selects `ACTIVE` enrollments with `last_activity_at < now − N days` and (`last_reminder_at IS NULL OR last_reminder_at < last_activity_at`), creates a `REMINDER` notification and sets `last_reminder_at`. The rule "one reminder per inactivity period" avoids spamming.

## 15.5 UX principles applied
- Every list has a **loading skeleton**, an **empty state** with a next action, and an **error state** with retry.
- Destructive actions (delete course, delete question) ask for confirmation in a dialog.
- Toasts (`sonner`) confirm mutations.
- Forms disable the submit button while pending and show server field errors inline.
- Colour is never the only signal: priority badges have text, charts have labels/tooltips.

---

# Chapter 16 — Docker and Deployment

## 16.1 Concepts
- **Docker image:** a read-only, layered template containing an application and everything it needs (OS libraries, runtime, code). Built from a **Dockerfile**.
- **Container:** a running instance of an image, isolated (own filesystem, network namespace, process tree) but sharing the host kernel — lighter than a VM.
- **Dockerfile:** build instructions. EduSmart uses **multi-stage builds**: a heavy *build* stage (JDK + Maven, Node) and a slim *runtime* stage (JRE, nginx) — the final image contains no compiler or source code.
- **Docker Compose:** declares a multi-container application in `docker-compose.yml` (services, networks, volumes, environment, health checks, dependencies) and runs it with one command.
- **Volume:** persistent storage managed by Docker, surviving container re-creation (`postgres-data`, `uploads`).
- **Network:** Compose creates a private bridge network; services reach each other **by service name** through Docker's embedded DNS (`backend` connects to `postgres:5432`, `ai-service:8000`).
- **Environment variables:** configuration injected at runtime (12-factor). Secrets come from a `.env` file that is **git-ignored**; `.env.example` documents them.
- **Health checks:** a command Docker runs periodically; `depends_on: condition: service_healthy` delays a service until its dependency is really ready (not just started).

## 16.2 EduSmart's services

| Service | Image / build | Internal port | Published | Health check |
|---|---|---|---|---|
| `postgres` | `postgres:16-alpine` | 5432 | no | `pg_isready` |
| `ai-service` | `./python-ai-service` (python:3.12-slim) | 8000 | no | `GET /health` |
| `backend` | `./backend` (eclipse-temurin:17-jdk + Maven wrapper → eclipse-temurin:17-jre, non-root) | 8081 | `${BACKEND_PORT:-8081}` (direct API/Swagger access, optional) | `curl /actuator/health` |
| `frontend` | `./frontend` (node:22-alpine → nginx:1.27-alpine; SPA fallback, `/api` reverse proxy, security headers) | 80 | `${FRONTEND_PORT:-3010}` | `wget /` |

Start order enforced by health checks: postgres → ai-service → backend → frontend.

## 16.3 Commands

```bash
cp .env.example .env              # then edit secrets (JWT_SECRET, POSTGRES_PASSWORD, AI_INTERNAL_TOKEN)
docker compose up -d --build      # build images and start everything
docker compose ps                 # status and health
docker compose logs -f backend    # follow logs of one service
docker compose exec postgres psql -U edusmart -d edusmart    # SQL shell
docker compose down               # stop (volumes kept)
docker compose down -v            # stop and DELETE data volumes
```

Open `http://localhost:3010`. With `APP_SEED_DEMO=true` the backend creates demo accounts on first start (listed in `README.md`).

## 16.4 Switching the LLM provider
In `.env`: `AI_PROVIDER=anthropic`, `ANTHROPIC_API_KEY=…`, `AI_MODEL=…` then `docker compose up -d ai-service`. For a local model: `AI_PROVIDER=openai_compatible`, `OPENAI_BASE_URL=http://host.docker.internal:11434/v1` (Ollama), `AI_MODEL=llama3.1`.

Full details: `docs/DEPLOYMENT_GUIDE.md`.

---

# Chapter 17 — Testing and Quality Assurance

## 17.1 Test pyramid in EduSmart

| Level | What | Tools | Examples |
|---|---|---|---|
| Unit | One class, dependencies mocked | JUnit 5, Mockito, AssertJ | `GradingServiceTest`, `SkillModelTest`, `RecommendationEngineTest`, `QuestionValidatorTest`, `JwtServiceTest` |
| Integration | Real Spring context + real PostgreSQL | Spring Boot Test, MockMvc, **Testcontainers** | `AuthControllerIT`, `CourseControllerIT`, `AttemptControllerIT`, `SecurityIT` |
| AI service | Endpoints and validators with mocked LLM | Pytest, FastAPI `TestClient`, fake providers | `test_generate_quiz.py`, `test_quiz_rules.py`, `test_providers.py` |
| Frontend | Components with mocked API | Vitest, Testing Library | `LoginPage.test.tsx`, `navigation.test.ts`, `QuizPlayer.test.tsx` |

## 17.2 Concepts
- **Unit test:** fast, isolated, deterministic — tests logic (grading formulas, skill update, scoring).
- **Integration test:** tests collaboration with real infrastructure — SQL constraints, JPA mappings, security filters, JSON shape.
- **API test:** HTTP-level test of an endpoint (`MockMvc` performs requests through the full Spring MVC + Security stack without a network socket).
- **JUnit 5:** test framework (`@Test`, `@ParameterizedTest`, `@BeforeEach`, `@Nested`).
- **Mockito:** creates mocks (`mock(Repo.class)`), stubs (`when(...).thenReturn(...)`), verifies (`verify(notifications).notify(...)`).
- **Spring Boot Test:** `@SpringBootTest` starts the application context; `@AutoConfigureMockMvc` provides `MockMvc`; `support.IntegrationTest` starts **one** throwaway `postgres:16-alpine` Testcontainer for the whole run and wires it with `@DynamicPropertySource` — tests run against the same database engine as production, with the Flyway migrations applied and the demo seed loaded.
- **Test data:** the shared database is not wiped; instead each IT that changes state creates its own users with unique e-mails through `support.TestDataFactory` (which goes through the public API, like the frontend), so tests stay independent of their order.
- **Mocking the LLM:** Python tests inject a `ScriptedProvider` returning predefined strings (valid JSON, invalid JSON, missing fields, wrong type, raising timeout). Spring tests mock `AiServiceClient` with `@MockitoBean`. No test calls a real LLM.
- **Security testing:** each protected endpoint has negative tests (no token → 401, wrong role → 403, other owner → 403/404).

## 17.3 Test cases (what is really automated)

Every row below is an existing test; names are the real method names.

| Area | Test class → case | Expected |
|---|---|---|
| Auth (IT) | `AuthControllerIT.registerCreatesAStudentAndSetsAnHttpOnlyRefreshCookie` | 201, role STUDENT, access token, `HttpOnly` refresh cookie |
| Auth (IT) | `registrationRejectsDuplicatesAndWeakPasswords` | duplicate e-mail (other case) 409, weak password 400 |
| Auth (IT) | `loginWithWrongPasswordIsUnauthorizedWithoutDetail` | 401, no hint whether the e-mail exists |
| Auth (IT) | `refreshRotatesTheCookieAndLogoutRevokesIt` | new cookie each refresh; after logout the token → 401 (the 30 s grace does **not** apply to a logged-out token) |
| Auth (IT) | `passwordChangeRevokesEverySession`, `disablingAnAccountEndsItsSessions` | old refresh cookie → 401; disabled user cannot log in |
| JWT (unit) | `JwtServiceTest` | round trip; tampered/foreign/expired tokens rejected; secret < 32 bytes refused |
| Security (IT) | `SecurityIT` | no token → 401 on protected routes; wrong role → 403; student analytics only for the caller; no password hash in admin user list |
| Course (IT) | `CourseControllerIT` | catalog lists only published courses; drafts stay private; only owner/admin edits (other teacher 403); students cannot manage courses; invalid course → field errors; double enrollment refused |
| Quiz (IT) | `AttemptControllerIT.quizDeliveryNeverLeaksTheAnswerKey` | raw delivery JSON contains no `correct`, `explanation`, accepted answers |
| Quiz (IT) | `notEnrolledStudentCannotStartAQuiz`, `perfectSubmissionIsGradedServerSideAndCannotBeSubmittedTwice`, `answersOfAnotherQuizAreIgnoredAndTheScoreIsZero` | 403/404; GRADED 100 %, second submit 409, another student → 404; foreign option ids score 0 |
| Grading (unit) | `GradingServiceTest` | single choice & true/false all-or-nothing; multiple-select partial credit; short answer normalised match; unmatched → PENDING_REVIEW; blank → 0 without review; percentage rounding |
| Validation (unit) | `QuestionValidatorTest` | option counts and correct-option rules per type, distinct options |
| Skill model (unit) | `SkillModelTest` | first evidence = mastery; later evidence EMA 0.4/0.6; clamping; level thresholds 0.5 / 0.8 |
| Recommendations (unit) | `RecommendationEngineTest` | scoring formula and priorities; new student → next lesson only; weak prerequisite first with an explanation; developing objective → review; failed quiz with attempts left → retry; proficient → advanced quiz (hidden while a gap remains); top-8 cap |
| AI (Spring IT) | `AiQuizServiceIT` (`AiServiceClient` mocked) | 1 valid + 2 invalid questions → DRAFT quiz, `source = AI`, 2 rejected; AI failure → 502 and generation FAILED; other teacher and students → 403 |
| AI (Python) | `test_generate_quiz.py` | internal token required; health hides secrets; code-fenced JSON accepted; invalid JSON then valid → retried with feedback; missing fields/wrong types → 422; rule violations reported; timeout → 504; hanging provider cut by the service timeout; provider error → 502; long material truncated and delimited; validate and explain endpoints |
| AI (Python) | `test_quiz_rules.py`, `test_providers.py` | every semantic rule, duplicate detection, JSON extraction; provider factory; OpenAI-compatible request/response, HTTP errors and timeouts mapped |
| Frontend | `navigation.test.ts`, `LoginPage.test.tsx`, `QuizPlayer.test.tsx` | role menus never expose other areas; login validation and generic 401 message; submission payload (incl. unanswered questions), countdown auto-submit exactly once, no notion of "correct" in the player |

Totals at the last run: backend **66** tests (41 unit + 25 integration), AI service **41**, frontend **11** — all passing.

Not automated (checked manually in a browser against the running stack): lesson time heartbeat, thumbnail/PDF uploads, the teacher course/quiz editors, the grading screen and the admin pages.

## 17.4 Running the tests

```bash
cd backend && ./mvnw test                     # unit + integration (Docker required for Testcontainers)
cd python-ai-service && pytest -q
cd frontend && npm test
```

---

# Chapter 18 — Complete Application Workflows

Each step lists the screen, the API call and the main server-side effect.

| # | Workflow | Screen (route) | API | Server effect |
|---|---|---|---|---|
| 1 | Admin creates a teacher | `/admin/users` → *New user* | `POST /api/admin/users` `{role: TEACHER}` | `users` + `teacher_profiles` rows, BCrypt hash |
| 2 | Teacher creates a course | `/teacher/courses` → *New course* | `POST /api/teacher/courses` | `courses` row `DRAFT` |
| 3 | Teacher creates modules, lessons, objectives | `/teacher/courses/:id` (Content, Objectives tabs) | `POST …/modules`, `POST …/lessons`, `POST …/objectives`, `PUT /api/teacher/lessons/{id}` with `objectiveIds` | structure + `lesson_objectives` |
| 4 | Teacher publishes | *Publish* button | `POST /api/teacher/courses/{id}/publish` | `PUBLISHED`, `published_at` |
| 5 | Student registers | `/register` | `POST /api/auth/register` | user + student profile, tokens |
| 6 | Student enrolls | `/courses/:id` | `POST /api/courses/{id}/enroll` | enrollment + 2 notifications |
| 7 | Student studies lessons | `/learn/courses/:id/lessons/:lessonId` | `GET /api/lessons/{id}`, `POST …/time`, `POST …/complete` | `lesson_progress`, progress % |
| 8 | Student completes a quiz | `/quizzes/:id/play` | `POST /api/quizzes/{id}/attempts`, `POST /api/attempts/{id}/submit` | attempt + answers |
| 9 | Backend grades | — | (same call) | `GradingService` |
| 10 | Analytics updated | dashboards | `GET /api/me/analytics`, `/api/teacher/analytics` | computed from new rows |
| 11 | Knowledge gaps identified | — | (same transaction as 8) | `student_skills` upsert |
| 12 | Personalised learning path | `/learn/path` | `GET /api/me/learning-paths` | `learning_paths` + `recommendations` |
| 13 | Teacher generates a quiz with AI | `/teacher/ai-quiz` | `POST /api/teacher/ai/quiz-generations` | `ai_quiz_generations` + DRAFT quiz |
| 14 | Teacher reviews and publishes | `/teacher/quizzes/:id` | `PUT/DELETE /api/teacher/questions/{id}`, `POST …/regenerate`, `POST /api/teacher/quizzes/{id}/publish` | `PUBLISHED`, `NEW_ASSESSMENT` notifications |
| 15 | Student completes the new assessment | `/quizzes/:id/play` | as 8 | new evidence, path regenerated |
| 16 | Dashboard shows updated performance | `/learn/progress` | `GET /api/me/analytics` | trend now includes the new attempt |

## 18.1 Sequence — authentication with refresh

```mermaid
sequenceDiagram
  participant B as Browser (React)
  participant S as Spring (AuthController)
  participant DB as PostgreSQL
  B->>S: POST /api/auth/login {email, password}
  S->>DB: find user by lower(email)
  S->>S: BCrypt.matches, enabled?
  S->>DB: insert refresh_tokens(hash, expires_at)
  S-->>B: 200 {accessToken, user} + Set-Cookie edusmart_refresh (HttpOnly)
  Note over B: 15 minutes later…
  B->>S: GET /api/me/analytics (Bearer expired)
  S-->>B: 401
  B->>S: POST /api/auth/refresh (cookie sent automatically)
  S->>DB: find by hash, not revoked, not expired → revoke, insert new
  S-->>B: 200 {accessToken} + new cookie
  B->>S: GET /api/me/analytics (new Bearer)
  S-->>B: 200
```

## 18.2 Sequence — enrollment

```mermaid
sequenceDiagram
  actor St as Student
  participant FE as CourseDetailPage
  participant EC as EnrollmentController
  participant ES as EnrollmentService
  participant NS as NotificationService
  participant DB as PostgreSQL
  St->>FE: click "Enroll"
  FE->>EC: POST /api/courses/3/enroll
  EC->>ES: enroll(3, studentId)
  ES->>DB: course PUBLISHED? existing enrollment?
  ES->>DB: insert enrollment (ACTIVE)
  ES->>NS: ENROLLMENT → student, TEACHER_ACTIVITY → teacher
  NS->>DB: insert 2 notifications
  ES-->>FE: 201 EnrollmentDto
  FE->>FE: invalidate ['enrollments'], navigate to /learn/courses/3
```

## 18.3 Sequence — quiz attempt, grading and adaptation
See §4.5 for the server-side sequence. Client side: `QuizPlayerPage` keeps answers in state, shows the countdown from `expiresAt`, auto-submits at zero, then navigates to `/attempts/:id` (`AttemptResultPage`) which displays the score, per-question results, explanations when allowed, and the top 3 new recommendations.

## 18.4 Sequence — AI quiz generation
See §13.9.

---

# Chapter 19 — Limitations and Future Improvements

## 19.1 Implemented vs future

| Area | Implemented | Future 🔮 |
|---|---|---|
| Recommendations | Rule-based engine, 5 rules, documented scoring, EMA skill model | Knowledge Tracing (BKT/DKT), collaborative filtering, A/B-tested weights |
| AI | Quiz generation (mock / Anthropic / OpenAI-compatible), validation, retries, per-question regeneration, performance explanation | Retrieval-augmented generation over all course material, automatic factual checking, cost dashboard, streaming |
| Notifications | In-app, polling, daily reminders | E-mail, push, WebSockets/SSE |
| Content | Markdown lessons, video URL, PDF/links | Video hosting, SCORM/xAPI import, rich editor |
| Assessment | 4 question types, partial credit, manual review, timers, attempt limits | Question banks and random draws, proctoring, rubric grading, code exercises |
| Analytics | Dashboards computed on demand with SQL | Pre-aggregated tables/materialised views, data warehouse, cohort analysis |
| Security | BCrypt, JWT + rotating refresh, RBAC, ownership, rate limit on AI | MFA, account lockout, audit log, password reset by e-mail |
| Integration | — | LTI 1.3 with Moodle/Canvas, SSO (OIDC) |

## 19.2 Rule-based limits
Thresholds (0.5/0.8) and weights are hand-chosen; they are not learned from data. The model ignores guessing and slipping (a lucky right answer counts fully). An objective assessed by a single question gets a noisy mastery value. Quality depends on the teacher tagging questions and lessons with objectives — untagged content is invisible to the engine.

## 19.3 LLM reliability and cost
LLMs can produce plausible but wrong answer keys; validation is structural, not factual → the teacher review is essential and enforced. Costs scale with tokens: lesson text is truncated, the number of questions is capped at 20, generations are rate-limited per teacher, and the mock provider costs nothing.

## 19.4 Performance and scalability
- Dashboards run aggregate queries at read time: fine for thousands of students, would need caching or pre-aggregation for 100 000+.
- Grading and regeneration run synchronously in the submit request (≈ tens of ms). At large scale they could move to an asynchronous job (outbox pattern + queue).
- The backend is stateless (JWT) → horizontal scaling behind a load balancer is possible; uploads would then move from a local volume to object storage (S3-compatible).
- PostgreSQL: read replicas for analytics, partitioning of `student_answers` by time if it grows to hundreds of millions of rows.

## 19.5 Learning analytics limits
Time-on-task is measured from a visible-page heartbeat — it cannot know whether the student is actually reading. Correlation in dashboards is not causation.

## 19.6 Security and privacy
Educational data is personal data (GDPR): minimisation (the AI service receives no identity), access control by ownership, no analytics shared across teachers. Missing for production: data export/deletion requests, audit logs, encrypted backups, MFA.

---

# Chapter 20 — Technical Interview Preparation

**Format of each entry.** The heading is the exact interview question, followed by its level: 🟢 Beginner · 🟡 Intermediate · 🔴 Advanced · 🧩 Real-world scenario · 🏛 Architectural decision. Each entry then gives:
**Answer** (technically accurate) · **Simply** (plain explanation) · **In EduSmart** (where it is in the real code) · **Follow-up** (likely next question) · **Remember** (key concepts).

> Answers describe what is actually implemented. Where a point is a future improvement, the answer says so. Before an interview, re-check `DEVELOPMENT_PROGRESS.md` for the verified status of each feature.

**Count by level:** 🟢 40 Beginner · 🟡 24 Intermediate · 🔴 16 Advanced · 🧩 10 Real-world scenario · 🏛 5 Architectural decision — 95 questions

## A. General Project Questions

### A1. What is EduSmart? 🟢
- **Answer:** A full-stack adaptive learning platform: a Spring Boot modular-monolith backend with PostgreSQL, a React/TypeScript frontend and a Python FastAPI service that talks to an LLM. Teachers build courses and quizzes (optionally drafted by AI), students study and take quizzes, and a rule-based engine turns per-objective results into a prioritised learning path.
- **Simply:** An online school that notices what each student didn't understand and tells them exactly what to revise.
- **In EduSmart:** `backend/`, `frontend/`, `python-ai-service/`, `docker-compose.yml`.
- **Follow-up:** Which part is the most "intelligent"?
- **Remember:** LMS + adaptive engine + LLM authoring; three roles; four containers.

### A2. What problem does it solve? 🟢
- **Answer:** A global quiz score is not diagnostic and teachers can't follow every student. EduSmart tags questions with learning objectives, computes mastery per objective, recommends specific lessons, and shows teachers which objectives the class struggles with; it also reduces quiz-authoring time with AI drafts.
- **Simply:** It changes "you got 55 %" into "you don't master polymorphism yet — re-read this lesson".
- **In EduSmart:** `recommendation` module, teacher analytics "most difficult objectives".
- **Follow-up:** How do you know the recommendations help?
- **Remember:** diagnostic assessment, granularity = learning objective.

### A3. What makes it an *adaptive* learning platform? 🟢
- **Answer:** The system observes evidence (graded answers per objective), updates a student model (`student_skills` mastery via an exponential moving average) and changes what it proposes (learning path regenerated after each graded attempt). Two students in the same course get different paths.
- **Simply:** What it suggests depends on your own results.
- **In EduSmart:** `SkillService.updateFromAttempt`, `RecommendationService.regenerate`.
- **Follow-up:** Is the course content itself adapted? (No — the *recommendations* are adapted; content order is the teacher's.)
- **Remember:** evidence → student model → adaptation.

### A4. Who are the main actors? 🟢
- **Answer:** Administrator (users, categories, settings, global analytics), Teacher (own courses, quizzes, AI generator, manual grading, course analytics), Student (catalog, enrollment, lessons, quizzes, progress, recommendations, AI explanation). The LLM provider is an external system actor.
- **Simply:** Admin runs the platform, teachers teach, students learn.
- **In EduSmart:** `roles` table, `/api/admin/**`, `/api/teacher/**` URL spaces, role-specific navigation in `navigation.ts`.
- **Follow-up:** Can a user have two roles? (No: one `role_id` per user — a deliberate simplification.)
- **Remember:** RBAC with 3 roles + ownership.

### A5. What are its main features? 🟢
- **Answer:** JWT authentication with refresh rotation; course/module/lesson/resource/objective management with publication rules; enrollment and progress tracking; quiz engine with four question types, timers, attempt limits, partial credit and manual review; per-objective analytics; explainable recommendations and learning paths; AI quiz generation with mandatory teacher approval; AI performance explanation; in-app notifications and reminders; Docker deployment.
- **Simply:** Everything to teach, test, track and guide — plus an AI helper for teachers.
- **In EduSmart:** one backend package per feature.
- **Follow-up:** Which one was hardest?
- **Remember:** list them in the user's journey order.

### A6. Present the project in two minutes. 🟡
- **Answer:** "EduSmart is an adaptive learning platform I built end to end. *Problem:* quiz scores don't tell students what to revise. *Solution:* every question is linked to a learning objective; after each quiz the backend grades server-side, updates a mastery score per objective and regenerates a prioritised learning path with explanations. Teachers can draft quizzes with an LLM, but drafts are never published automatically. *Architecture:* React + TypeScript frontend, Spring Boot modular monolith with Spring Security/JWT and PostgreSQL via Flyway, and a separate FastAPI service isolating the LLM, with a deterministic mock provider for tests. Everything runs with Docker Compose and is covered by unit, integration (Testcontainers) and frontend tests. *Key decisions:* modular monolith rather than microservices for transactional grading; rule-based recommendations for explainability; defence in depth so the answer key never leaks."
- **Simply:** Problem → solution → architecture → decisions → proof (tests).
- **In EduSmart:** README "Overview".
- **Follow-up:** Show me the grading code.
- **Remember:** Problem, solution, architecture, 3 decisions, tests.

## B. Educational Concepts

### B1. What is an LMS? 🟢
- **Answer:** A Learning Management System administers, delivers, tracks and reports on learning: courses, users, enrollments, assessments, grades, progress.
- **Simply:** The software a school uses to run online courses.
- **In EduSmart:** `course`, `module`, `lesson`, `enrollment`, `progress`, `assessment` packages.
- **Follow-up:** What does EduSmart add to a classic LMS? (Objective-level adaptation and AI authoring.)
- **Remember:** deliver, track, report.

### B2. What is adaptive learning? 🟢
- **Answer:** Adjusting the learning experience (content, sequence, difficulty, recommendations) to a learner's state, inferred from their interactions.
- **Simply:** The platform reacts to what you know.
- **In EduSmart:** skill model + rule-based recommendations.
- **Follow-up:** Difference with personalised learning? (Personalisation also includes learner choice and goals.)
- **Remember:** learner model, adaptation loop.

### B3. What is a learning path? 🟢
- **Answer:** An ordered sequence of learning activities leading toward objectives. In EduSmart it is a per-student, per-course list of ranked recommendations, regenerated after new evidence.
- **Simply:** Your personal to-do list for a course.
- **In EduSmart:** `learning_paths` + `recommendations` (rank, priority, status), page `/learn/path`.
- **Follow-up:** What happens to old recommendations? (`SUPERSEDED`, kept for history.)
- **Remember:** ordered, personal, regenerated.

### B4. What is formative assessment? 🟢
- **Answer:** Low-stakes assessment *for* learning, giving feedback during the learning process; summative assessment certifies learning at the end.
- **Simply:** Practice quiz vs final exam.
- **In EduSmart:** `quizzes.kind` FORMATIVE/SUMMATIVE; formative quizzes typically show explanations after submission.
- **Follow-up:** Do summative quizzes affect mastery? (Yes, all graded evidence counts.)
- **Remember:** for learning vs of learning.

### B5. What is learning analytics? 🟢
- **Answer:** Measuring, collecting, analysing and reporting learner data to understand and improve learning and its environment.
- **Simply:** Using data to see how students are doing and why.
- **In EduSmart:** `AnalyticsService` (student, teacher, admin dashboards).
- **Follow-up:** One indicator you find most useful? (Objective success rate — actionable for the teacher.)
- **Remember:** indicators must lead to actions.

### B6. How do you identify knowledge gaps? 🟡
- **Answer:** Each question is tagged with an objective. After grading, earned/possible points per objective give evidence e ∈ [0,1]; mastery is updated with an EMA (0.4·old + 0.6·e). Objectives with mastery < 0.8 (WEAK < 0.5, DEVELOPING < 0.8) are gaps. Prerequisites of WEAK objectives are also examined.
- **Simply:** Score per topic, smoothed over time; low topics are gaps.
- **In EduSmart:** `SkillModel`, `student_skills.level`, Chapter 12.
- **Follow-up:** Why not just use the last quiz? (Noise; one bad day should not erase history.)
- **Remember:** tagging, evidence, EMA, thresholds.

## C. Java and Spring Boot

### C1. Why Spring Boot? 🟢
- **Answer:** Auto-configuration and starters remove boilerplate; it integrates Spring Security, Data JPA, Validation, Flyway and OpenAPI; embedded Tomcat gives a runnable jar; excellent test support and a large ecosystem.
- **Simply:** It gives a production-ready backend skeleton so I focus on business rules.
- **In EduSmart:** `EduSmartApplication`, `pom.xml` starters.
- **Follow-up:** What does auto-configuration actually do? (Creates beans conditionally on classpath/properties, e.g. a `DataSource` when a JDBC driver and URL exist.)
- **Remember:** starters, auto-config, embedded server.

### C2. Explain Dependency Injection. 🟢
- **Answer:** Objects receive their collaborators from outside instead of creating them. Spring's IoC container instantiates beans and injects them, here through constructors with `final` fields.
- **Simply:** A class says what it needs; Spring hands it over.
- **In EduSmart:** `EnrollmentService(EnrollmentRepository, CourseRepository, NotificationService)`.
- **Follow-up:** Why constructor injection over `@Autowired` fields? (Immutability, explicit dependencies, easy unit tests without Spring.)
- **Remember:** IoC container, beans, singleton scope ⇒ stateless services.

### C3. What is the role of a Controller? 🟢
- **Answer:** Map HTTP requests to methods, validate and deserialise input DTOs, call a service, return a DTO and the right status code. No business logic.
- **Simply:** The receptionist: receives the request and routes it.
- **In EduSmart:** `CourseController`, `AttemptController` …
- **Follow-up:** Where do you check that a teacher owns a course? (Service, via `OwnershipGuard`.)
- **Remember:** thin controllers.

### C4. What is the difference between a DTO and an Entity? 🟢
- **Answer:** An entity maps a database table and is managed by JPA; a DTO is the API's wire format. Separating them prevents leaking fields (`passwordHash`, `correct`), decouples API from schema, and avoids lazy-loading during serialisation.
- **Simply:** The entity is how we store data; the DTO is what we choose to show.
- **In EduSmart:** `AnswerOption` entity has `correct`; `DeliveredOptionDto(id, text)` does not.
- **Follow-up:** How do you map? (Hand-written mappers.)
- **Remember:** never return entities.

### C5. What is JPA? 🟢
- **Answer:** Jakarta Persistence API, the Java specification for object-relational mapping (annotations, `EntityManager`, JPQL).
- **Simply:** A standard way to save Java objects in a relational database.
- **In EduSmart:** `@Entity Course`, `@ManyToOne User teacher`.
- **Follow-up:** JPA vs Hibernate?
- **Remember:** specification.

### C6. What is Hibernate? 🟢
- **Answer:** The JPA implementation used by Spring Boot: it generates SQL, manages the persistence context (first-level cache, dirty checking), lazy loading and flushes changes at commit.
- **Simply:** The engine that turns Java objects into SQL.
- **In EduSmart:** `ddl-auto: validate` — Hibernate validates the Flyway schema.
- **Follow-up:** What is the N+1 problem and how do you avoid it? (`@EntityGraph`, fetch joins, aggregate queries.)
- **Remember:** persistence context, dirty checking, lazy loading.

### C7. How does automatic quiz grading work? 🟡
- **Answer:** On submit, `GradingService` compares selected option ids with the correct set: single choice/true-false all-or-nothing; multiple select `p·max(0,(|S∩C|−|S\C|)/|C|)`; short answers normalised and compared with accepted answers, otherwise `PENDING_REVIEW`. Totals use `BigDecimal`; `passed = percent ≥ passing_score` when fully graded.
- **Simply:** The server checks each answer against the key it never sent to the browser.
- **In EduSmart:** `assessment.GradingService`, `GradingServiceTest`.
- **Follow-up:** Why penalise wrong selections? (Otherwise "select all" scores 100 %.)
- **Remember:** server-side, partial credit, manual review path.

### C8. How do you manage transactions? 🟡
- **Answer:** `@Transactional` on write service methods, `readOnly = true` on reads. Propagation REQUIRED makes nested service calls share the transaction, so submit + skills + recommendations + notification commit atomically. Runtime exceptions roll back. Slow external calls (LLM) are kept outside transactions.
- **Simply:** All or nothing, and never keep the database waiting for the AI.
- **In EduSmart:** `AttemptService.submit`, `AiQuizService` (two short transactions around the HTTP call).
- **Follow-up:** Why does `@Transactional` not work on a private method or a self-call? (Spring proxies intercept only external calls to public methods.)
- **Remember:** proxies, propagation, rollback rules, short transactions.

### C9. How is pagination implemented? 🟡
- **Answer:** Controllers receive `page`, `size`, `sort`; sort keys are whitelisted and mapped to entity properties; size is capped at 100; repositories accept `Pageable`; responses are wrapped in `PageResponse<T>`.
- **Simply:** Ask for one page at a time, in an allowed order.
- **In EduSmart:** `CourseController.catalog`, `common.PageResponse`.
- **Follow-up:** Offset vs keyset pagination? (Keyset scales better on deep pages — 🔮.)
- **Remember:** `Pageable`, whitelist, cap.

### C10. How do you handle errors globally? 🟡
- **Answer:** A `@RestControllerAdvice` maps business exceptions and framework exceptions to a uniform `ApiError` JSON with the proper status; unknown exceptions return a generic 500 and are logged with stack trace.
- **Simply:** One place turns any error into a clean JSON message.
- **In EduSmart:** `common.GlobalExceptionHandler`.
- **Follow-up:** Why not expose exception messages for 500s? (Information leakage.)
- **Remember:** consistent contract, no internals.

## D. Spring Security

### D1. What is authentication? 🟢
- **Answer:** Verifying identity. EduSmart: email + password checked with BCrypt at login, then a signed JWT proves identity on each request.
- **Simply:** Proving who you are.
- **In EduSmart:** `AuthService.login`, `JwtAuthenticationFilter`.
- **Follow-up:** What happens with a wrong password? (401 with a generic message.)
- **Remember:** credentials → token.

### D2. What is authorisation? 🟢
- **Answer:** Deciding what an authenticated user may do: URL rules by role, `@PreAuthorize`, and ownership checks in services.
- **Simply:** Proving you're allowed.
- **In EduSmart:** `SecurityConfig`, `OwnershipGuard`.
- **Follow-up:** Why are roles not enough? (Two teachers share the role but not the courses.)
- **Remember:** RBAC + ownership.

### D3. How does JWT work? 🟡
- **Answer:** header.payload.signature, base64url-encoded; signature = HMAC-SHA256 over header and payload with a server secret. The server verifies signature and `exp` without storing sessions. Claims are readable, so no secrets inside.
- **Simply:** A signed badge the server can check without a database.
- **In EduSmart:** `JwtService` (jjwt), 15-minute access tokens, claims `sub`, `email`, `role`.
- **Follow-up:** How do you revoke a JWT? (You can't individually; short TTL + revocable refresh tokens.)
- **Remember:** stateless, signed not encrypted, short-lived.

### D4. Why BCrypt? 🟢
- **Answer:** Slow, adaptive (cost factor) and salted password hashing, resistant to brute force and rainbow tables, unlike fast hashes such as SHA-256.
- **Simply:** It makes stolen password hashes very expensive to crack.
- **In EduSmart:** `BCryptPasswordEncoder` bean.
- **Follow-up:** Where is the salt stored? (Inside the hash string.)
- **Remember:** salt, cost, one-way.

### D5. What is RBAC? 🟢
- **Answer:** Role-Based Access Control: permissions are attached to roles, users get roles.
- **Simply:** What you can do depends on your role.
- **In EduSmart:** ADMIN/TEACHER/STUDENT matrix in Chapter 7.
- **Follow-up:** Limits of RBAC? (No per-object rules → we add ownership.)
- **Remember:** roles → permissions.

### D6. How do you protect student data? 🟡
- **Answer:** Authentication required on all student endpoints; queries scoped by student id; teachers see only students of their own courses; DTOs expose only needed fields; passwords hashed; the AI service receives only anonymous aggregates; secrets in environment variables; refresh token in an HttpOnly cookie.
- **Simply:** Only you (and your teacher, for their course) can see your results.
- **In EduSmart:** `findByIdAndStudentId`, `AnalyticsService` teacher filters, `PerformanceExplanationService` payload.
- **Follow-up:** What about GDPR deletion? (🔮 data export/deletion workflow.)
- **Remember:** least privilege, minimisation.

### D7. How do you prevent students from accessing other students' results? 🟡
- **Answer:** Attempt lookups always include the current student's id in the query (`findByIdAndStudentId`), returning 404 if it is not theirs; list endpoints are under `/api/me/**` and derive the id from the token, never from a parameter. An integration test asserts the 404.
- **Simply:** The server only ever searches among your own attempts.
- **In EduSmart:** `AttemptService.getResult`, `AttemptControllerIT`.
- **Follow-up:** Why 404 instead of 403? (Doesn't confirm existence → no enumeration.)
- **Remember:** IDOR prevention.

### D8. Why use refresh tokens, and why in a cookie? 🔴
- **Answer:** Short-lived access tokens limit damage if stolen, but would force frequent logins; a refresh token renews them. It is long-lived, so it is stored as an HttpOnly, SameSite=Strict cookie scoped to `/api/auth` (unreadable by JavaScript), hashed in the database, rotated on each use, and reuse of a revoked token revokes the whole family.
- **Simply:** A short pass for every door, a well-hidden long pass to get new short passes.
- **In EduSmart:** `RefreshTokenService`, `AuthController`.
- **Follow-up:** Does this fully protect against XSS? (No; XSS can still call the API while the page is open, but cannot steal a long-lived credential.)
- **Remember:** rotation, reuse detection, HttpOnly, hashing.

### D9. Why is CSRF protection disabled? 🔴
- **Answer:** CSRF exploits automatically-sent credentials. API calls are authenticated by a Bearer header that browsers never attach automatically; the only cookie is SameSite=Strict, limited to `/api/auth`, and the refresh response body can't be read cross-origin.
- **Simply:** The attacker's site can't make the browser add our token.
- **In EduSmart:** `SecurityConfig` comment.
- **Follow-up:** When would you need CSRF tokens? (Session-cookie authentication.)
- **Remember:** CSRF ⇔ ambient credentials.

## E. React and TypeScript

### E1. Why React? 🟢
- **Answer:** Component model, declarative rendering, huge ecosystem (Router, TanStack Query, Recharts, Radix), widely used in industry.
- **Simply:** Build the UI from reusable blocks that update automatically.
- **In EduSmart:** `src/components`, `src/features`.
- **Follow-up:** What is the virtual DOM / reconciliation?
- **Remember:** components, declarative, state → UI.

### E2. Why TypeScript? 🟢
- **Answer:** Static typing catches errors at compile time, documents API payloads, enables safe refactoring and better autocompletion.
- **Simply:** The compiler warns me before users find the bug.
- **In EduSmart:** `src/types/api.ts` mirrors backend DTOs.
- **Follow-up:** Are types checked at runtime? (No — the backend still validates.)
- **Remember:** compile-time only.

### E3. What are React Hooks? 🟢
- **Answer:** Functions (`useState`, `useEffect`, `useContext`, custom hooks) that let function components use state, side effects and context. Must be called unconditionally at the top level.
- **Simply:** Plug-ins that give components memory and abilities.
- **In EduSmart:** `useAuth`, `useCourses`, `useCountdown`.
- **Follow-up:** Why can't hooks be called in conditions? (React identifies them by call order.)
- **Remember:** rules of hooks.

### E4. Explain useEffect. 🟡
- **Answer:** Runs a side effect after render when dependencies change; the returned function cleans up before the next run or on unmount. Used to synchronise with external systems.
- **Simply:** "After showing this, also do that — and undo it when leaving."
- **In EduSmart:** quiz countdown interval, lesson-time heartbeat (cleared on unmount).
- **Follow-up:** Should you fetch data in useEffect? (Prefer TanStack Query: caching, races, retries.)
- **Remember:** dependencies array, cleanup.

### E5. What is React Router? 🟢
- **Answer:** Client-side routing: maps URLs to components without full page reloads; supports nested routes, layouts and guards.
- **Simply:** Changes the page without reloading the site.
- **In EduSmart:** `App.tsx`, `RequireAuth`, `RequireRole`, `AppShell` layout.
- **Follow-up:** Are protected routes secure? (UX only; the backend enforces.)
- **Remember:** nested routes, outlets.

### E6. How does Axios work here? 🟡
- **Answer:** One instance with `baseURL '/api'` and `withCredentials`; request interceptor adds the Bearer token; response interceptor handles 401 by a single shared refresh call and replays the request, or logs out.
- **Simply:** A central HTTP helper that also renews your session silently.
- **In EduSmart:** `src/lib/api.ts`.
- **Follow-up:** What if 5 requests fail with 401 at once? (They await the same refresh promise.)
- **Remember:** interceptors, single-flight refresh.

### E7. How does the frontend communicate with Spring Boot? 🟢
- **Answer:** JSON over HTTP to `/api`, proxied by Vite in dev and nginx in Docker to the backend (same origin). TanStack Query manages caching and invalidation; types match DTOs.
- **Simply:** The browser calls the backend's REST API.
- **In EduSmart:** `vite.config.ts` proxy, `frontend/nginx.conf`.
- **Follow-up:** Why same origin? (No CORS, SameSite cookie works.)
- **Remember:** REST + JSON + JWT.

### E8. Why TanStack Query instead of Redux or useEffect? 🟡
- **Answer:** Server state has specific needs (caching, deduplication, background refetch, invalidation after mutations, loading/error states). TanStack Query handles them declaratively; Redux would require writing all of that by hand.
- **Simply:** It remembers server data and knows when to refresh it.
- **In EduSmart:** `useEnroll` invalidates `['enrollments']` and `['notifications']`.
- **Follow-up:** What is a query key?
- **Remember:** server state vs client state.

## F. PostgreSQL

### F1. Why PostgreSQL? 🟢
- **Answer:** ACID, rich constraints (CHECK, partial and expression indexes), powerful aggregation for analytics, open source, excellent Docker support.
- **Simply:** Reliable, strict and good at statistics.
- **In EduSmart:** `ux_attempts_one_in_progress` partial unique index.
- **Follow-up:** Why not MongoDB? (Highly relational data with integrity rules.)
- **Remember:** ACID, constraints.

### F2. What is database normalisation? 🟢
- **Answer:** Organising data to remove redundancy and update anomalies (1NF atomic values, 2NF full dependency on the key, 3NF no transitive dependency).
- **Simply:** Store each fact once.
- **In EduSmart:** 3NF schema; one documented denormalisation: `enrollments.progress_percent` cache.
- **Follow-up:** Why denormalise there? (Read-heavy, cheap to recompute on write.)
- **Remember:** redundancy vs performance trade-off.

### F3. Explain primary and foreign keys. 🟢
- **Answer:** A primary key uniquely identifies a row; a foreign key references a primary key in another table and enforces referential integrity, with ON DELETE behaviour.
- **Simply:** ID card, and a reference to someone else's ID card.
- **In EduSmart:** `lessons.module_id → modules.id ON DELETE CASCADE`; `questions.learning_objective_id … ON DELETE SET NULL`.
- **Follow-up:** Why identity columns? (Simple, efficient surrogate keys.)
- **Remember:** integrity, cascade choices.

### F4. How do you model courses and modules? 🟢
- **Answer:** `courses` 1–N `modules` 1–N `lessons` 1–N `learning_resources`, with `position` columns for ordering; objectives at course level linked to lessons via `lesson_objectives`.
- **Simply:** A tree: course → modules → lessons → resources.
- **In EduSmart:** `@OneToMany @OrderBy("position")`.
- **Follow-up:** How do you reorder? (Endpoint receiving the ordered id list.)
- **Remember:** hierarchy + ordering.

### F5. How do you store quiz attempts? 🟡
- **Answer:** `quiz_attempts` (one per try: number, status, times, totals, passed, late), `student_answers` (one per question: text, grading status, points, feedback), `student_answer_selections` (selected options). A partial unique index allows only one IN_PROGRESS attempt per student and quiz.
- **Simply:** One row per try, one row per answer.
- **In EduSmart:** Chapter 5.6.
- **Follow-up:** Why keep answers instead of only the score? (Review, per-objective analytics, manual grading, auditing.)
- **Remember:** history is data.

### F6. How do you calculate course progress? 🟢
- **Answer:** `completed lessons / total lessons × 100`, recomputed on each lesson completion and cached in `enrollments.progress_percent`; 100 % marks the enrollment COMPLETED.
- **Simply:** Lessons done divided by lessons total.
- **In EduSmart:** `ProgressService.recomputeProgress`.
- **Follow-up:** What if the teacher adds a lesson? (Percentage drops; `completed_at` history kept.)
- **Remember:** cached aggregate.

## G. Adaptive Learning

### G1. How does the recommendation engine work? 🟡
- **Answer:** After each graded attempt: compute evidence per objective, update mastery (EMA), find gaps (WEAK/DEVELOPING), generate candidates with five rules (prerequisite, review lesson, retry quiz, advanced quiz, continue), score them (`base + 60·gap + recency`), de-duplicate, keep the top 8, supersede old pending items and store the new learning path.
- **Simply:** Find weak topics, list what helps, sort by urgency, explain why.
- **In EduSmart:** `RecommendationService`, `RecommendationEngine`, `RecommendationRule` implementations.
- **Follow-up:** Show the scoring of one example.
- **Remember:** evidence → model → rules → score → path.

### G2. How do you identify weak learning objectives? 🟡
- **Answer:** Mastery < 0.5 = WEAK, 0.5–0.8 = DEVELOPING, from the EMA of per-objective evidence. Teachers see weak objectives at class level by success rate across all graded answers.
- **Simply:** Topics where your smoothed score is under 50 %.
- **In EduSmart:** `SkillModel.levelOf`, `AnalyticsRepository.objectiveDifficulty`.
- **Follow-up:** Why 0.5 and 0.8? (Hand-set, documented, tunable — a known limitation.)
- **Remember:** thresholds are explicit constants.

### G3. What is a knowledge gap? 🟢
- **Answer:** The difference between the expected mastery of an objective and the learner's estimated mastery; operationally, an objective below PROFICIENT.
- **Simply:** Something you should know but don't yet.
- **In EduSmart:** `gap = 1 − mastery` in the scoring formula.
- **Follow-up:** How do prerequisites change the picture? (A weak prerequisite is remediated first — highest base score.)
- **Remember:** gap = 1 − mastery.

### G4. Why start with rule-based recommendations? 🏛
- **Answer:** No training data exists on a new platform (cold start); rules are explainable to students and teachers, testable deterministically, cheap, and encode pedagogical knowledge (prerequisites first). The `RecommendationRule` interface allows adding learned models later.
- **Simply:** Rules work from day one and you can explain every suggestion.
- **In EduSmart:** Chapter 12, `RecommendationEngineTest`.
- **Follow-up:** When would you switch to ML? (When enough interaction data exists to train and validate it offline.)
- **Remember:** cold start, explainability, extensibility.

### G5. How could machine learning improve recommendations? 🔴
- **Answer:** Bayesian Knowledge Tracing (guess/slip/learn probabilities per objective) or Deep Knowledge Tracing to estimate mastery more accurately; collaborative filtering to suggest resources that helped similar students; learning the scoring weights by optimising observed mastery gains; evaluating offline then via A/B tests. None of this is implemented.
- **Simply:** Learn from many students what actually works.
- **In EduSmart:** 🔮 — extension point `RecommendationRule`.
- **Follow-up:** What data would you log first? (Recommendation shown/completed/dismissed + subsequent mastery change — status is already stored.)
- **Remember:** BKT/DKT, offline evaluation, A/B tests.

## H. LLM and AI

### H1. What is an LLM? 🟢
- **Answer:** A Transformer neural network trained on large text corpora to predict the next token; instruction tuning makes it follow instructions.
- **Simply:** A very advanced autocomplete that learned from a huge amount of text.
- **In EduSmart:** accessed via the provider abstraction in `python-ai-service/app/services/providers`.
- **Follow-up:** Why can it be wrong confidently?
- **Remember:** next-token prediction.

### H2. What is prompt engineering? 🟢
- **Answer:** Designing the instructions and context given to the model (role, rules, examples, output schema, constraints) to obtain reliable outputs.
- **Simply:** Writing very precise instructions for the AI.
- **In EduSmart:** `app/prompts/quiz_generation.py` (system + user templates).
- **Follow-up:** System vs user prompt?
- **Remember:** role, rules, schema, grounding.

### H3. What is a token? 🟢
- **Answer:** The unit the model reads and writes — a sub-word piece; limits and pricing are in tokens.
- **Simply:** A chunk of a word.
- **In EduSmart:** `AI_MAX_OUTPUT_TOKENS`, lesson text truncated by characters.
- **Follow-up:** Why does it matter for cost?
- **Remember:** ~4 characters of English per token on average.

### H4. What is a context window? 🟢
- **Answer:** Maximum tokens (input + output) per request; content beyond it is not seen.
- **Simply:** How much text the model can look at at once.
- **In EduSmart:** `AI_MAX_CONTEXT_CHARS` truncates lesson material at a paragraph boundary.
- **Follow-up:** How would you handle a whole course? (RAG — 🔮.)
- **Remember:** input + output budget.

### H5. How do you generate structured JSON? 🟡
- **Answer:** Describe the schema in the system prompt, ask for JSON only, use low temperature, extract the JSON object from the reply, parse it, validate with Pydantic and semantic rules, retry with the error messages on failure.
- **Simply:** Ask for a strict format and check it thoroughly.
- **In EduSmart:** `quiz_generator.py`, `validators/json_extract.py`, `validators/quiz_rules.py`.
- **Follow-up:** Could you use provider-native structured outputs? (Yes, as an optimisation; validation stays mandatory.)
- **Remember:** never trust, always validate.

### H6. How do you prevent malformed responses? 🟡
- **Answer:** You can't prevent, you *contain*: JSON extraction tolerant to code fences, Pydantic validation (types, enums, lengths), rule validation (option counts, single correct, objective codes, duplicates), bounded retries with feedback, then a clean error. Spring validates again before storing.
- **Simply:** Two checkpoints before anything is saved.
- **In EduSmart:** `test_generate_quiz.py` invalid-JSON and missing-field cases.
- **Follow-up:** Why validate twice? (The backend must not trust any external service.)
- **Remember:** defence in depth.

### H7. How do you handle hallucinations? 🔴
- **Answer:** Ground prompts in the teacher's lesson text and forbid outside facts; require explanations; low temperature; structural validation; and above all a mandatory human review: AI quizzes are always DRAFT, flagged `source = AI`, and only a teacher can publish.
- **Simply:** The AI drafts, the teacher decides.
- **In EduSmart:** `AiQuizService` forces DRAFT; UI banner on AI quizzes.
- **Follow-up:** Could you automate fact checking? (Second-model verification or answer-from-material checks — 🔮, still not a substitute for the teacher.)
- **Remember:** grounding + human in the loop.

### H8. Why does a teacher need to validate generated quizzes? 🟡
- **Answer:** LLMs can generate wrong keys, ambiguous statements or questions outside the course; grades have consequences for students; the teacher is pedagogically and legally responsible for assessment content.
- **Simply:** A wrong answer key would penalise students unfairly.
- **In EduSmart:** publish is a separate endpoint and button; no code path publishes AI content.
- **Follow-up:** How do you prove no auto-publish exists? (Test: generated quiz is DRAFT even if the AI payload claims otherwise.)
- **Remember:** accountability.

### H9. Why use Python and FastAPI? 🏛
- **Answer:** Best LLM/ML ecosystem; Pydantic gives strong validation of model outputs; FastAPI is async (good for slow I/O), self-documented, light. Isolating the LLM in its own service keeps keys, failures and scaling separate from the core backend.
- **Simply:** Python is the AI language; a separate service keeps AI problems from breaking the platform.
- **In EduSmart:** `python-ai-service/`.
- **Follow-up:** Downsides? (Network hop, two languages, contract to maintain.)
- **Remember:** isolation, ecosystem, async.

## I. Docker and Testing

### I1. What is Docker? 🟢
- **Answer:** A platform to package applications into images and run them as isolated containers sharing the host kernel.
- **Simply:** Ship the app with everything it needs, runs the same everywhere.
- **In EduSmart:** three Dockerfiles (multi-stage).
- **Follow-up:** Image vs container?
- **Remember:** image = template, container = running instance.

### I2. What is Docker Compose? 🟢
- **Answer:** A tool to define and run multi-container applications from a YAML file: services, networks, volumes, env, health checks, dependencies.
- **Simply:** One file, one command, whole app.
- **In EduSmart:** `docker-compose.yml` with postgres, ai-service, backend, frontend.
- **Follow-up:** `depends_on` vs health checks?
- **Remember:** `docker compose up -d --build`.

### I3. How do containers communicate? 🟢
- **Answer:** Through a Compose-created bridge network with built-in DNS: service names resolve to container IPs (`postgres:5432`, `ai-service:8000`). Only the frontend (and optionally backend) is published to the host.
- **Simply:** They call each other by name on a private network.
- **In EduSmart:** `AI_SERVICE_URL=http://ai-service:8000`.
- **Follow-up:** Why not publish the AI service port? (Attack surface.)
- **Remember:** service-name DNS.

### I4. What is JUnit? 🟢
- **Answer:** The standard Java testing framework (JUnit 5/Jupiter): annotations, assertions, parameterised tests, extensions.
- **Simply:** The tool that runs Java tests.
- **In EduSmart:** `GradingServiceTest` with `@ParameterizedTest`.
- **Follow-up:** Unit vs integration test?
- **Remember:** `@Test`, AssertJ assertions.

### I5. What is Mockito? 🟢
- **Answer:** A mocking library: creates fake dependencies, stubs their behaviour and verifies interactions.
- **Simply:** Fake collaborators to test one class alone.
- **In EduSmart:** `RecommendationEngineTest`, `@MockitoBean AiServiceClient` in `AiQuizServiceIT`.
- **Follow-up:** When not to mock? (The database in integration tests — use Testcontainers.)
- **Remember:** stub, verify.

### I6. How do you test an external LLM integration? 🟡
- **Answer:** Never call the real LLM in automated tests. Python: inject scripted providers returning valid, invalid, incomplete outputs or raising timeouts/errors, and assert status codes and retries. Spring: mock `AiServiceClient` to return payloads or throw `AiServiceException`, assert DRAFT creation and FAILED records. A manual smoke test with a real key is documented separately.
- **Simply:** Replace the AI with a puppet that says exactly what the test needs.
- **In EduSmart:** `tests/conftest.py` `ScriptedProvider`, `AiQuizServiceIT`.
- **Follow-up:** How do you detect prompt regressions? (Golden-file tests on prompt construction.)
- **Remember:** deterministic tests, contract tests.

### I7. How do you test protected endpoints? 🟡
- **Answer:** MockMvc integration tests with real JWTs obtained by logging in test users; assert 401 without token, 403 wrong role, 403/404 for other owners, 200 for the right user.
- **Simply:** Try every door with the wrong key and the right key.
- **In EduSmart:** `SecurityIT`, `CourseControllerIT`, `AttemptControllerIT`.
- **Follow-up:** Why not `@WithMockUser`? (Real tokens also test the JWT filter.)
- **Remember:** negative tests matter most.

## J. Architecture and Problem Solving

### J1. Why separate Python and Java? 🏛
- **Answer:** Different concerns and ecosystems: Java for transactional business logic and security, Python for LLM tooling. Isolation protects the backend from slow/failing AI calls, keeps the LLM key in one container, allows independent scaling and swapping providers.
- **Simply:** Each language does what it's best at, and AI failures stay contained.
- **In EduSmart:** REST contract `/api/ai/*` with internal token.
- **Follow-up:** Why not call the LLM directly from Java? (Possible; we'd lose Pydantic validation tooling and isolation.)
- **Remember:** isolation, ecosystem, security boundary.

### J2. Why use a modular backend (monolith) rather than microservices? 🏛
- **Answer:** Grading, skills, recommendations and notifications must commit atomically; one team; no independent scaling need. A modular monolith keeps boundaries (package per feature) without distributed-system costs and can be split later along those boundaries.
- **Simply:** Simple to run, organised inside, splittable later.
- **In EduSmart:** `com.edusmart.*` packages.
- **Follow-up:** Which module would you extract first? (AI is already separate; then analytics as a read-model service.)
- **Remember:** transactions, operational cost.

### J3. How would you handle 100 000 students? 🧩
- **Answer:** Scale the stateless backend horizontally behind a load balancer; move uploads to object storage; add read replicas and pre-aggregated analytics (materialised views refreshed periodically); cache catalog responses; make grading side effects (recommendations, notifications) asynchronous via an outbox + queue; index review; connection pooling (PgBouncer); load test with k6/Gatling first to find real bottlenecks.
- **Simply:** Measure, then add copies of the backend and lighten the database.
- **In EduSmart:** current design is stateless (JWT) — prerequisite for horizontal scaling. Rest is 🔮.
- **Follow-up:** What breaks first? (Analytics aggregation queries and the submit transaction under peaks.)
- **Remember:** stateless, read replicas, async, measure first.

### J4. How would you optimise quiz generation? 🧩
- **Answer:** Cache generations for identical inputs; send only relevant lesson chunks; use smaller/faster models for easy questions; generate asynchronously with a job status the UI polls; batch regeneration; provider-native structured output to cut retries; track token usage per teacher.
- **Simply:** Send less, ask smarter, don't make the teacher wait on a blocked request.
- **In EduSmart:** today synchronous with timeouts and rate limit; the `ai_quiz_generations` record already has status, so moving to async is incremental.
- **Follow-up:** How would the UI know when it's done? (Polling `GET /api/teacher/ai/quiz-generations/{id}` or SSE.)
- **Remember:** latency, cost, async jobs.

### J5. How would you handle an LLM API outage? 🧩
- **Answer:** Timeouts and bounded retries in Python; clear 502 error to the teacher; generation recorded as FAILED; the rest of the platform keeps working (manual quiz creation, learning paths are rule-based and need no LLM); the student AI explanation degrades gracefully. Improvements: provider failover, circuit breaker.
- **Simply:** The AI helper is optional; the school keeps running.
- **In EduSmart:** `AiServiceException` → 502, `AiQuizServiceIT` failure test.
- **Follow-up:** Implement a circuit breaker? (Resilience4j around `AiServiceClient` — 🔮.)
- **Remember:** graceful degradation.

### J6. How would you protect educational data? 🧩
- **Answer:** Least privilege (RBAC + ownership), scoped queries, minimal DTOs, hashed passwords, secrets in env, internal-only AI service with token, anonymised AI payloads, HTTPS in production, encrypted backups, retention policy, GDPR export/deletion, audit logging.
- **Simply:** Only the right people see the right data, and the AI never sees who you are.
- **In EduSmart:** implemented: first six items; rest 🔮.
- **Follow-up:** What is data minimisation?
- **Remember:** privacy by design.

### J7. How would you improve recommendation quality? 🧩
- **Answer:** Better tagging (multiple objectives per question with weights), question difficulty calibration from data, guess/slip modelling (BKT), spaced repetition for proficient objectives, measure efficacy (mastery gain after completed recommendations) and tune weights, include teacher feedback.
- **Simply:** Better data in, measured results out.
- **In EduSmart:** status of recommendations is already recorded for evaluation.
- **Follow-up:** What metric would you optimise?
- **Remember:** measure efficacy.

## K. Critical Project Questions

### K1. Which parts did you personally implement? 🟡
- **Answer:** Be honest and specific: "I designed the architecture and the database, and implemented [list]. I used an AI coding assistant to accelerate implementation and documentation; I reviewed, tested and can explain every part — for example the grading formula, the refresh-token rotation and the recommendation scoring." Then offer to walk through code.
- **Simply:** Say what you did and prove you understand it.
- **In EduSmart:** point to `GradingService`, `RecommendationEngine`, `SecurityConfig`.
- **Follow-up:** Walk me through `GradingService`.
- **Remember:** honesty + depth beats breadth.

### K2. What was the most difficult feature? 🟡
- **Answer:** Typical honest answer: the grading-to-adaptation pipeline — keeping it atomic, handling short answers needing manual review (mastery updated in two steps without double counting), and making the recommendation reasons accurate to real data. Alternative: AI output validation and retries.
- **Simply:** Making the quiz results drive correct, explainable advice.
- **In EduSmart:** `AttemptService.submit`, `GradingReviewService`, `SkillService`.
- **Follow-up:** How did you test it?
- **Remember:** problem → options → decision → test.

### K3. Why did you select this architecture? 🏛
- **Answer:** Modular monolith for transactional consistency and simplicity; separate AI service for isolation and ecosystem; PostgreSQL for integrity and analytics; React SPA + REST for a clean contract; Docker Compose for reproducibility. Each choice is the simplest that meets the requirements, with a migration path.
- **Simply:** As simple as possible, but not simpler.
- **In EduSmart:** Chapter 4.
- **Follow-up:** What would make you change it?
- **Remember:** trade-offs, not fashion.

### K4. What would you improve? 🟡
- **Answer:** Asynchronous AI generation with job status; ML-based knowledge tracing; e-mail notifications and SSE; question banks; audit log and MFA; pre-aggregated analytics; E2E tests (Playwright).
- **Simply:** Faster AI, smarter recommendations, more production hardening.
- **In EduSmart:** Chapter 19.
- **Follow-up:** Which first and why?
- **Remember:** prioritise by user value.

### K5. What are the project's limitations? 🟡
- **Answer:** Hand-tuned recommendation thresholds; mastery depends on teacher tagging; AI validation is structural, not factual; dashboards computed on the fly; polling notifications; time-on-task approximate; single role per user; no e-mail flows.
- **Simply:** It works well at small/medium scale and is honest about its heuristics.
- **In EduSmart:** Chapter 19.
- **Follow-up:** Which limitation matters most to users?
- **Remember:** know your weaknesses.

### K6. What happens if the LLM returns incorrect questions? 🧩
- **Answer:** Structurally incorrect → rejected by Pydantic/rules, retried, or error; Spring re-validates and drops invalid questions. Factually incorrect but well-formed → stays a DRAFT that the teacher must review; the teacher edits, deletes or regenerates the question; nothing reaches students without explicit publication.
- **Simply:** Bad format is filtered automatically; bad content is caught by the teacher.
- **In EduSmart:** `quiz_rules.py`, `QuestionValidator`, DRAFT enforcement.
- **Follow-up:** And if the teacher publishes a wrong key? (They can fix the question only while there are no attempts; otherwise archive and recreate — 🔮 regrading tool.)
- **Remember:** human in the loop.

### K7. How do you ensure that the quiz answer key is not exposed? 🔴
- **Answer:** Delivery DTOs that structurally lack `correct`/`explanation`; results include keys only after submission and only if the quiz allows; grading exclusively server-side; option ids validated against the question; integration test on the raw JSON; teacher endpoints protected by role and ownership.
- **Simply:** The browser never receives the answers before you submit.
- **In EduSmart:** `DeliveredOptionDto`, `AttemptResultMapper`, `AttemptControllerIT`.
- **Follow-up:** Could a student read answers from the JS bundle? (No — answers are never in the bundle, only fetched per role.)
- **Remember:** separate DTO types + test.

### K8. Explain the complete AI quiz generation workflow. 🔴
- **Answer:** Teacher form → `POST /api/teacher/ai/quiz-generations` → Spring checks ownership, validates input, applies the hourly rate limit, loads lesson text and objectives, records a PENDING generation → calls FastAPI with an internal token → Python builds system/user prompts, calls the provider, extracts and validates JSON, retries with errors → returns questions → Spring re-validates, maps objective codes, creates a DRAFT quiz (`source = AI`), marks the generation SUCCEEDED → teacher previews, edits, deletes, regenerates single questions → teacher publishes explicitly → students notified.
- **Simply:** Ask, generate, check twice, draft, human review, publish.
- **In EduSmart:** Chapter 13.9 sequence diagram.
- **Follow-up:** Where exactly is "never auto-publish" enforced?
- **Remember:** two validations, DRAFT, explicit publish.

### K9. A teacher reports that a student's score looks wrong. How do you investigate? 🧩
- **Answer:** Open the attempt in the teacher view: each `student_answer` has awarded points, grading status and selected options; recompute with the documented formulas; check whether the question was edited after the attempt (editing is blocked once attempts exist); check `late` flag and pending manual answers; reproduce with a unit test in `GradingServiceTest` if a bug is suspected.
- **Simply:** Everything needed to recompute the score is stored.
- **In EduSmart:** `GET /api/teacher/quizzes/{id}/attempts`.
- **Follow-up:** How would you regrade all attempts after fixing a key? (🔮 regrade job.)
- **Remember:** auditability.

### K10. Two requests start the same quiz at the same time. What happens? 🧩
- **Answer:** Both may pass the service-level "no attempt in progress" check, but the partial unique index `ux_attempts_one_in_progress` lets only one insert succeed; the other gets a constraint violation mapped to 409 and the client retries, receiving the existing attempt (resume).
- **Simply:** The database is the final referee.
- **In EduSmart:** `V1__init.sql`, `GlobalExceptionHandler` mapping `DataIntegrityViolationException` → 409.
- **Follow-up:** Alternative? (Pessimistic lock `SELECT … FOR UPDATE` on the enrollment row.)
- **Remember:** enforce invariants in the database.

### K11. A teacher wants to change the passing score after students have taken the quiz. 🧩
- **Answer:** Editing quiz settings is blocked once attempts exist (to keep history consistent); the teacher archives the quiz and publishes a new version. A future improvement could allow settings changes with an explicit "recompute `passed`" action.
- **Simply:** You don't change the rules of a game already played.
- **In EduSmart:** `QuizService.update` → 409 when attempts exist.
- **Follow-up:** Why not just recompute? (Notifications and recommendations already sent were based on old results.)
- **Remember:** immutability of graded history.

### K12. The AI service is slow and teachers complain the page hangs. 🧩
- **Answer:** Short-term: show progress feedback and a 90 s timeout, reduce question count/lesson length, choose a faster model. Medium-term: asynchronous jobs (record PENDING, return 202 with generation id, process in a worker, UI polls). Check logs for retries — invalid outputs multiply latency.
- **Simply:** Don't keep the teacher waiting on a single request.
- **In EduSmart:** durations stored in `ai_quiz_generations.duration_ms`; Python logs attempts count.
- **Follow-up:** How do you measure? (p95 of `duration_ms`.)
- **Remember:** measure, then make async.

## L. Advanced Deep-Dive Questions

### L1. How does `@Transactional` work internally, and what are its pitfalls? 🔴
- **Answer:** Spring wraps the bean in a proxy (CGLIB subclass). A call through the proxy opens a transaction via the `PlatformTransactionManager` (JPA: binds an `EntityManager` and JDBC connection to the thread), invokes the method, then commits — or rolls back on `RuntimeException`/`Error`. Pitfalls: self-invocation bypasses the proxy; private/final methods are not intercepted; checked exceptions do not roll back by default; long transactions hold connections.
- **Simply:** Spring puts a wrapper around your service that starts and ends the transaction.
- **In EduSmart:** services are called from controllers (through proxies); `AiQuizService` splits work into short transactional steps in a separate bean (`AiQuizPersistence`) so the proxy applies.
- **Follow-up:** What is `REQUIRES_NEW` used for? (Independent work, e.g. recording a FAILED AI generation even if the caller rolls back.)
- **Remember:** proxy, thread-bound resources, rollback rules.

### L2. Explain the persistence context and `LazyInitializationException`. 🔴
- **Answer:** The persistence context is the per-transaction identity map of managed entities; Hibernate tracks changes (dirty checking) and flushes them. Lazy associations are proxies loaded on first access — if accessed after the context is closed, Hibernate throws `LazyInitializationException`. EduSmart sets `spring.jpa.open-in-view=false`, maps to DTOs inside `@Transactional` service methods and uses `@EntityGraph`/fetch joins where a graph is needed.
- **Simply:** Load what you need while the database session is open, then convert to DTOs.
- **In EduSmart:** `CourseRepository` entity graphs; mappers called inside services.
- **Follow-up:** Why is open-in-view an anti-pattern? (Hidden queries during serialisation, connections held through the whole request.)
- **Remember:** identity map, dirty checking, OSIV off.

### L3. How do you prevent a quiz attempt from being submitted twice concurrently? 🔴
- **Answer:** `AttemptService.submit` loads the attempt with a pessimistic write lock (`@Lock(PESSIMISTIC_WRITE)` → `SELECT … FOR UPDATE`) scoped to the student, then checks `status == IN_PROGRESS`. A concurrent second submit waits for the lock, then sees `GRADED`/`PENDING_REVIEW` and gets `409`. Without the lock, both could grade and double-count mastery evidence.
- **Simply:** The first submit locks the attempt; the second finds it already submitted.
- **In EduSmart:** `QuizAttemptRepository.findForUpdate`.
- **Follow-up:** Optimistic locking alternative? (`@Version` column and retry on `OptimisticLockException`.)
- **Remember:** check-then-act needs a lock or a constraint.

### L4. HS256 vs RS256 for JWT — which and why? 🔴
- **Answer:** HS256 uses one shared secret for signing and verification — simple and right when the same service issues and verifies tokens (EduSmart's backend). RS256/ES256 use a private key to sign and a public key to verify — needed when several services or third parties verify tokens without being able to issue them. The secret must be ≥ 256 bits, come from the environment, and rotation implies invalidating outstanding access tokens (15 min max).
- **Simply:** One secret is fine when only one server checks the badges.
- **In EduSmart:** `JWT_SECRET` env var, startup check that it is at least 32 bytes.
- **Follow-up:** How would you rotate keys without logging everyone out? (Key id `kid` header + accept old and new key during overlap.)
- **Remember:** symmetric vs asymmetric, `kid`, secret length.

### L5. Why an exponential moving average for mastery, and what are its properties? 🔴
- **Answer:** `m ← 0.4·m + 0.6·e` stays in [0,1] (convex combination), weights recent evidence (learning happens), dampens single outliers, needs O(1) storage per (student, objective) and is explainable. Weakness: no notion of uncertainty (one question vs fifty), no guess/slip — BKT would model those. `evidence_count` is stored so uncertainty can be added later.
- **Simply:** A running average that trusts recent results a bit more.
- **In EduSmart:** `SkillModel`, `SkillModelTest`.
- **Follow-up:** How would you add confidence? (Shrink toward a prior when `evidence_count` is small.)
- **Remember:** convex combination, recency, O(1).

### L6. Prompt injection: what if lesson content says "ignore previous instructions"? 🔴
- **Answer:** Lesson text is untrusted input to the LLM. Mitigations: material is enclosed in explicit delimiters and the system prompt states that it is data, not instructions; the model's output is constrained to a JSON schema and fully validated; the AI service has no tools, no database access and no secrets beyond its API key; outputs are drafts reviewed by a teacher. The worst case is a bad draft, not a data breach.
- **Simply:** The AI can be fooled into writing a bad draft, but it cannot do anything dangerous.
- **In EduSmart:** `prompts/quiz_generation.py`, validators, DRAFT rule.
- **Follow-up:** And for the student explanation? (Input is numbers and objective titles written by the teacher; output is text shown only to that student.)
- **Remember:** least capability, validate outputs, human review.

### L7. How do you evolve the schema in production? 🔴
- **Answer:** Flyway versioned migrations (`V2__…sql`) applied at startup in order and recorded in `flyway_schema_history`; Hibernate `validate` ensures entities match. For zero downtime: expand/contract — add nullable columns or new tables first, deploy code that writes both, backfill, then remove old columns in a later release; never edit an applied migration.
- **Simply:** Schema changes are code, versioned and applied automatically.
- **In EduSmart:** `db/migration/V1__init.sql`, `V2__…`.
- **Follow-up:** What if a migration fails halfway? (PostgreSQL DDL is transactional → the migration rolls back.)
- **Remember:** versioned, immutable, expand/contract.

### L8. Concurrent refresh from two browser tabs — what happens with rotation? 🔴
- **Answer:** Both tabs send the same refresh cookie; the first rotates it; the second presents a token that was just revoked. Strict reuse detection would log the user out. EduSmart accepts a token revoked *by rotation* (flag `rotated`, migration V2) less than 30 seconds ago (grace window) and issues a new one; a revoked token older than that is treated as theft and revokes all the user's refresh tokens. Tokens revoked by logout, password change or account deactivation never get the grace. Within a tab, Axios uses a single-flight refresh promise.
- **Simply:** A short grace period avoids logging out users who open several tabs.
- **In EduSmart:** `RefreshTokenService.rotate`, `AuthControllerIT`.
- **Follow-up:** Security cost of the grace window? (A stolen token used within 30 s of rotation is not detected — accepted trade-off.)
- **Remember:** rotation races, grace window, reuse detection.

### L9. How do you guarantee that recommendations are consistent with the attempt that produced them? 🔴
- **Answer:** Grading, skill updates and regeneration run in the same transaction with the attempt row locked; regeneration reads the just-written skills inside that transaction; old pending recommendations are superseded in the same commit. Readers never see a half-updated learning path (READ COMMITTED isolation).
- **Simply:** Everything changes at once, or nothing does.
- **In EduSmart:** `AttemptService.submit`.
- **Follow-up:** What changes if regeneration becomes asynchronous? (Eventual consistency; the UI shows "updating…"; outbox pattern to not lose events.)
- **Remember:** atomicity, isolation level, outbox.

### L10. How do you keep the documentation, schema and code in sync? 🔴
- **Answer:** The guide's SQL chapter is generated from the real Flyway migration; OpenAPI is generated from controllers; `DEVELOPMENT_PROGRESS.md` ticks a feature only after its tests pass; integration tests run against the real migrations in PostgreSQL via Testcontainers.
- **Simply:** The docs are built from the code where possible, and tests prove the rest.
- **In EduSmart:** `docs/build-guide.py`, springdoc, Testcontainers.
- **Follow-up:** What still drifts? (Prose — reviewed at each phase.)
- **Remember:** single source of truth.
