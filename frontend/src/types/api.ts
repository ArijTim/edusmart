/**
 * Payloads of the Spring Boot API (mirrors the backend DTO records).
 * The backend omits null fields (Jackson non_absent), so every nullable field is optional here.
 */
export type Role = 'ADMIN' | 'TEACHER' | 'STUDENT'
export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD'
export type CourseDifficulty = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED'
export type CourseStatus = 'DRAFT' | 'PUBLISHED' | 'ARCHIVED'
export type QuizStatus = CourseStatus
export type QuestionType = 'SINGLE_CHOICE' | 'MULTIPLE_SELECT' | 'TRUE_FALSE' | 'SHORT_ANSWER'
export type QuizKind = 'FORMATIVE' | 'SUMMATIVE'
export type QuizSource = 'MANUAL' | 'AI'
export type AttemptStatus = 'IN_PROGRESS' | 'PENDING_REVIEW' | 'GRADED'
export type GradingStatus = 'AUTO_GRADED' | 'PENDING_REVIEW' | 'MANUALLY_GRADED'
export type EnrollmentStatus = 'ACTIVE' | 'COMPLETED' | 'DROPPED'
export type ResourceType = 'PDF' | 'LINK' | 'VIDEO'
export type SkillLevel = 'WEAK' | 'DEVELOPING' | 'PROFICIENT'
export type Priority = 'HIGH' | 'MEDIUM' | 'LOW'
export type RecommendationType = 'STUDY_PREREQUISITE' | 'REVIEW_LESSON' | 'RETRY_QUIZ' | 'ADVANCED_QUIZ' | 'CONTINUE_LESSON'
export type RecommendationStatus = 'PENDING' | 'COMPLETED' | 'DISMISSED' | 'SUPERSEDED'
export type NotificationType = 'ENROLLMENT' | 'NEW_ASSESSMENT' | 'QUIZ_RESULT' | 'RECOMMENDATION' | 'TEACHER_ACTIVITY' | 'REMINDER' | 'SYSTEM'

export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number }
export interface ApiErrorBody {
  status: number; error: string; message?: string; path?: string
  fieldErrors?: { field: string; message: string }[]
}

// ---------- users & auth
export interface User {
  id: number; email: string; firstName: string; lastName: string; fullName: string; role: Role
  enabled: boolean; createdAt?: string; lastLoginAt?: string
}
export interface AuthResponse { accessToken: string; expiresIn: number; user: User }
export interface Profile {
  user: User; bio?: string; educationLevel?: string; learningGoal?: string; expertise?: string; website?: string
}
export interface Setting { key: string; value: string; description?: string }

// ---------- courses
export interface Category { id: number; name: string; slug: string; description?: string }
export interface CourseCard {
  id: number; title: string; summary: string; difficulty: CourseDifficulty; status: CourseStatus
  category?: Category; teacherId: number; teacherName: string; thumbnailUrl?: string
  moduleCount: number; lessonCount: number; totalMinutes: number; enrollmentCount: number
  publishedAt?: string; updatedAt?: string
}
export interface OutlineLesson { id: number; title: string; estimatedMinutes: number; position: number }
export interface OutlineModule { id: number; title: string; description?: string; position: number; lessons: OutlineLesson[] }
export interface Ref { id: number; title: string }
export interface ObjectiveRef { id: number; code: string; title: string }
export interface CourseDetail {
  card: CourseCard; description?: string; language?: string; prerequisites: Ref[]; modules: OutlineModule[]
  objectives: ObjectiveRef[]; viewerEnrollment?: { enrollmentId: number; status: EnrollmentStatus; progressPercent: number }
  viewerIsOwner: boolean
}
export interface CourseRequest {
  title: string; summary: string; description?: string; categoryId?: number | null
  difficulty: CourseDifficulty; language?: string; prerequisiteIds?: number[]
}

// ---------- content
export interface Resource { id: number; type: ResourceType; title: string; url?: string; fileSize?: number; createdAt?: string }
export interface Objective {
  id: number; code: string; title: string; description?: string; prerequisiteIds: number[]; lessonIds: number[]; questionCount: number
}
export interface EditorLesson {
  id: number; moduleId: number; title: string; content?: string; videoUrl?: string; estimatedMinutes: number
  position: number; objectives: ObjectiveRef[]; resources: Resource[]
}
export interface EditorModule { id: number; title: string; description?: string; position: number; lessons: EditorLesson[] }
export interface CourseContent { courseId: number; courseTitle: string; status: CourseStatus; modules: EditorModule[]; objectives: Objective[] }
export interface LessonView {
  id: number; title: string; content?: string; videoUrl?: string; estimatedMinutes: number; courseId: number
  courseTitle: string; moduleId: number; moduleTitle: string; objectives: ObjectiveRef[]; resources: Resource[]
  completed: boolean; timeSpentSeconds: number; previousLessonId?: number; nextLessonId?: number
}

// ---------- enrollment & progress
export interface Enrollment {
  id: number; courseId: number; courseTitle: string; courseSummary?: string; difficulty: CourseDifficulty
  thumbnailUrl?: string; teacherName: string; status: EnrollmentStatus; progressPercent: number
  enrolledAt: string; completedAt?: string; lastActivityAt?: string; nextLesson?: Ref
}
export interface EnrollmentAdmin {
  id: number; studentId: number; studentName: string; studentEmail: string; courseId: number; courseTitle: string
  status: EnrollmentStatus; progressPercent: number; enrolledAt: string; lastActivityAt?: string
}
export interface CourseProgress {
  courseId: number; status: EnrollmentStatus; progressPercent: number; completedLessons: number
  totalLessons: number; completedLessonIds: number[]; completedAt?: string
}

// ---------- assessment
export interface OptionInput { text: string; correct: boolean }
export interface QuestionRequest {
  type: QuestionType; statement: string; explanation?: string; difficulty: Difficulty; points: number
  objectiveId?: number | null; options: OptionInput[]
}
export interface QuizRequest {
  title: string; description?: string; moduleId?: number | null; lessonId?: number | null; kind: QuizKind
  difficulty: Difficulty; durationMinutes?: number | null; passingScore: number; maxAttempts: number
  shuffleQuestions: boolean; showAnswersAfterSubmit: boolean
}
export interface EditorOption { id: number; text: string; correct: boolean; position: number }
export interface EditorQuestion {
  id: number; type: QuestionType; statement: string; explanation?: string; difficulty: Difficulty; points: number
  position: number; objective?: ObjectiveRef; options: EditorOption[]
}
export interface QuizSummary {
  id: number; courseId: number; courseTitle: string; moduleId?: number; lessonId?: number; title: string
  description?: string; kind: QuizKind; difficulty: Difficulty; status: QuizStatus; source: QuizSource
  durationMinutes?: number; passingScore: number; maxAttempts: number; shuffleQuestions: boolean
  showAnswersAfterSubmit: boolean; questionCount: number; totalPoints: number; hasAttempts: boolean
  publishedAt?: string; updatedAt?: string
}
export interface QuizEditor { quiz: QuizSummary; questions: EditorQuestion[] }

/** Delivery payloads: by design they carry no answer key. */
export interface DeliveredQuestion { id: number; type: QuestionType; statement: string; points: number; options: { id: number; text: string }[] }
export interface QuizDelivery { id: number; title: string; description?: string; durationMinutes?: number; passingScore: number; questions: DeliveredQuestion[] }
export interface AttemptStart { attemptId: number; attemptNumber: number; startedAt: string; expiresAt?: string; quiz: QuizDelivery }

export interface StudentAttemptSummary {
  id: number; attemptNumber: number; status: AttemptStatus; scorePercent?: number; passed?: boolean; startedAt: string; submittedAt?: string
}
export interface StudentQuiz {
  id: number; courseId: number; courseTitle: string; title: string; description?: string; kind: QuizKind
  difficulty: Difficulty; durationMinutes?: number; passingScore: number; maxAttempts: number; questionCount: number
  attemptsUsed: number; inProgressAttemptId?: number; bestScore?: number; passed?: boolean; attempts: StudentAttemptSummary[]
}
export interface AnswerSubmission { questionId: number; selectedOptionIds?: number[]; textAnswer?: string }
export interface QuestionResult {
  questionId: number; type: QuestionType; statement: string; points: number; awardedPoints: number
  gradingStatus: GradingStatus; correct?: boolean; selectedOptionIds?: number[]; textAnswer?: string; feedback?: string
  options: { id: number; text: string; correct?: boolean }[]; explanation?: string; acceptedAnswers?: string[]
  objective?: ObjectiveRef
}
export interface ObjectiveScore { objectiveId: number; code: string; title: string; earned: number; possible: number; percent: number }
export interface AttemptResult {
  id: number; quizId: number; quizTitle: string; courseId: number; courseTitle: string; studentName: string
  attemptNumber: number; status: AttemptStatus; startedAt: string; submittedAt?: string; late: boolean
  earnedPoints?: number; maxPoints?: number; scorePercent?: number; passed?: boolean; passingScore: number
  answersRevealed: boolean; attemptsLeft: number; questions: QuestionResult[]; objectives: ObjectiveScore[]
}
export interface AttemptListItem {
  id: number; quizId: number; quizTitle: string; courseId: number; courseTitle: string; studentId: number
  studentName: string; attemptNumber: number; status: AttemptStatus; scorePercent?: number; passed?: boolean
  late: boolean; submittedAt?: string
}
export interface PendingAnswer {
  answerId: number; attemptId: number; quizId: number; quizTitle: string; courseId: number; studentName: string
  statement: string; points: number; textAnswer?: string; acceptedAnswers: string[]; submittedAt?: string
}

// ---------- adaptive learning
export interface Recommendation {
  id: number; type: RecommendationType; title: string; reason: string; courseId: number; courseTitle: string
  objectiveId?: number; objectiveCode?: string; objectiveTitle?: string; lessonId?: number; quizId?: number
  score: number; priority: Priority; status: RecommendationStatus; rank: number; createdAt: string
}
export interface LearningPath { courseId: number; courseTitle: string; summary?: string; generatedAt?: string; items: Recommendation[] }

// ---------- analytics
export interface TrendPoint { attemptId: number; submittedAt: string; quizTitle: string; scorePercent: number; passed?: boolean }
export interface WeakObjective {
  objectiveId: number; code: string; title: string; courseId: number; courseTitle: string; mastery: number; level: SkillLevel; evidenceCount: number
}
export interface StudentDashboard {
  enrolledCourses: number; activeCourses: number; completedCourses: number; averageProgress?: number
  quizAverage?: number; passRate?: number; gradedAttempts: number; learningSeconds: number; lessonsCompleted: number
  trend: TrendPoint[]; recentResults: TrendPoint[]; knowledgeGaps: WeakObjective[]
  skillLevels: { level: SkillLevel; count: number }[]
  courses: { courseId: number; title: string; progressPercent: number; status: EnrollmentStatus; bestQuizAverage?: number }[]
}
export interface TeacherDashboard {
  courses: number; publishedCourses: number; students: number; enrollments: number; completionRate?: number
  averageScore?: number; pendingReviews: number; gradedAttempts: number
  scoreDistribution: { band: string; students: number }[]
  difficultObjectives: { objectiveId: number; code: string; title: string; courseTitle: string; successRate: number; students: number; answers: number }[]
  coursesOverview: { courseId: number; title: string; status: CourseStatus; students: number; completionRate?: number; averageProgress?: number; averageScore?: number; attempts: number }[]
}
export interface AdminDashboard {
  students: number; teachers: number; admins: number; publishedCourses: number; draftCourses: number
  archivedCourses: number; enrollments: number; activeEnrollments: number; completedEnrollments: number
  gradedAttempts: number; aiGenerations: number; notificationsUnread: number
  enrollmentsPerMonth: { month: string; count: number }[]; attemptsPerDay: { day: string; count: number }[]
  topCourses: { courseId: number; title: string; teacherName: string; enrollments: number }[]
}

// ---------- AI
export interface GenerateQuizRequest {
  courseId: number; moduleId?: number | null; lessonId?: number | null; topic: string; difficulty: Difficulty
  questionCount: number; questionTypes: QuestionType[]; title?: string
}
export interface Generation {
  id: number; courseId: number; courseTitle: string; topic: string; difficulty: Difficulty; questionCount: number
  questionTypes: string; status: 'PENDING' | 'SUCCEEDED' | 'FAILED'; provider?: string; model?: string
  errorMessage?: string; quizId?: number; durationMs?: number; createdAt: string
}
export interface GenerationResult { generation: Generation; quizId: number; questionsCreated: number; questionsRejected: number }
export interface PerformanceExplanation {
  courseId: number; courseTitle: string; summary: string; strengths: string[]; focusAreas: string[]; studyTips: string[]
  generatedBy: string; generatedAt?: string
}

// ---------- notifications
export interface Notification { id: number; type: NotificationType; title: string; message: string; link?: string; read: boolean; createdAt: string }
