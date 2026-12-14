# EduSmart — Interview Questions

> Generated from Chapter 20 of `EDUSMART_GUIDE.md` by `docs/build-guide.py`. Edit `docs/guide-src/`, not this file.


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
