import { lazy, Suspense } from 'react'
import { Navigate, Route, Routes } from 'react-router'
import { homeFor, useAuth } from '@/auth/AuthContext'
import { RedirectIfAuthenticated, RequireAuth, RequireRole } from '@/auth/guards'
import { AppShell } from '@/components/layout/AppShell'
import { FullPageLoader } from '@/components/ui/feedback'
import { LoginPage } from '@/pages/auth/LoginPage'
import { RegisterPage } from '@/pages/auth/RegisterPage'

// Role areas are split into separate chunks: a student never downloads the teacher editor.
const StudentDashboardPage = lazy(() => import('@/pages/student/StudentDashboardPage'))
const CourseCatalogPage = lazy(() => import('@/pages/student/CourseCatalogPage'))
const CourseDetailPage = lazy(() => import('@/pages/student/CourseDetailPage'))
const MyLearningPage = lazy(() => import('@/pages/student/MyLearningPage'))
const CourseLearnPage = lazy(() => import('@/pages/student/CourseLearnPage'))
const LessonPage = lazy(() => import('@/pages/student/LessonPage'))
const LearningPathPage = lazy(() => import('@/pages/student/LearningPathPage'))
const ProgressPage = lazy(() => import('@/pages/student/ProgressPage'))
const QuizIntroPage = lazy(() => import('@/pages/student/QuizIntroPage'))
const QuizPlayerPage = lazy(() => import('@/pages/student/QuizPlayerPage'))
const AttemptResultPage = lazy(() => import('@/pages/student/AttemptResultPage'))

const TeacherDashboardPage = lazy(() => import('@/pages/teacher/TeacherDashboardPage'))
const TeacherCoursesPage = lazy(() => import('@/pages/teacher/TeacherCoursesPage'))
const CourseEditorPage = lazy(() => import('@/pages/teacher/CourseEditorPage'))
const QuizEditorPage = lazy(() => import('@/pages/teacher/QuizEditorPage'))
const AiQuizGeneratorPage = lazy(() => import('@/pages/teacher/AiQuizGeneratorPage'))
const GradingPage = lazy(() => import('@/pages/teacher/GradingPage'))
const TeacherAnalyticsPage = lazy(() => import('@/pages/teacher/TeacherAnalyticsPage'))
const TeacherAttemptPage = lazy(() => import('@/pages/teacher/TeacherAttemptPage'))

const AdminDashboardPage = lazy(() => import('@/pages/admin/AdminDashboardPage'))
const AdminUsersPage = lazy(() => import('@/pages/admin/AdminUsersPage'))
const AdminCoursesPage = lazy(() => import('@/pages/admin/AdminCoursesPage'))
const AdminCategoriesPage = lazy(() => import('@/pages/admin/AdminCategoriesPage'))
const AdminEnrollmentsPage = lazy(() => import('@/pages/admin/AdminEnrollmentsPage'))
const AdminSettingsPage = lazy(() => import('@/pages/admin/AdminSettingsPage'))

const NotificationsPage = lazy(() => import('@/pages/shared/NotificationsPage'))
const ProfilePage = lazy(() => import('@/pages/shared/ProfilePage'))
const NotFoundPage = lazy(() => import('@/pages/shared/NotFoundPage'))

function Home() {
  const { user, status } = useAuth()
  if (status === 'loading') return <FullPageLoader />
  return <Navigate to={user ? homeFor(user.role) : '/login'} replace />
}

export function App() {
  return (
    <Suspense fallback={<FullPageLoader />}>
      <Routes>
        <Route path="/" element={<Home />} />
        <Route element={<RedirectIfAuthenticated />}>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
        </Route>

        <Route element={<RequireAuth />}>
          <Route element={<AppShell />}>
            <Route path="/courses" element={<CourseCatalogPage />} />
            <Route path="/courses/:courseId" element={<CourseDetailPage />} />
            <Route path="/notifications" element={<NotificationsPage />} />
            <Route path="/profile" element={<ProfilePage />} />

            <Route element={<RequireRole roles={['STUDENT']} />}>
              <Route path="/dashboard" element={<StudentDashboardPage />} />
              <Route path="/learn" element={<MyLearningPage />} />
              <Route path="/learn/courses/:courseId" element={<CourseLearnPage />} />
              <Route path="/learn/courses/:courseId/lessons/:lessonId" element={<LessonPage />} />
              <Route path="/learn/path" element={<LearningPathPage />} />
              <Route path="/learn/progress" element={<ProgressPage />} />
              <Route path="/quizzes/:quizId" element={<QuizIntroPage />} />
              <Route path="/quizzes/:quizId/play" element={<QuizPlayerPage />} />
              <Route path="/attempts/:attemptId" element={<AttemptResultPage />} />
            </Route>

            <Route element={<RequireRole roles={['TEACHER', 'ADMIN']} />}>
              <Route path="/teacher" element={<TeacherDashboardPage />} />
              <Route path="/teacher/courses" element={<TeacherCoursesPage />} />
              <Route path="/teacher/courses/:courseId" element={<CourseEditorPage />} />
              <Route path="/teacher/quizzes/:quizId" element={<QuizEditorPage />} />
              <Route path="/teacher/ai-quiz" element={<AiQuizGeneratorPage />} />
              <Route path="/teacher/grading" element={<GradingPage />} />
              <Route path="/teacher/analytics" element={<TeacherAnalyticsPage />} />
              <Route path="/teacher/attempts/:attemptId" element={<TeacherAttemptPage />} />
            </Route>

            <Route element={<RequireRole roles={['ADMIN']} />}>
              <Route path="/admin" element={<AdminDashboardPage />} />
              <Route path="/admin/users" element={<AdminUsersPage />} />
              <Route path="/admin/courses" element={<AdminCoursesPage />} />
              <Route path="/admin/categories" element={<AdminCategoriesPage />} />
              <Route path="/admin/enrollments" element={<AdminEnrollmentsPage />} />
              <Route path="/admin/settings" element={<AdminSettingsPage />} />
            </Route>
            <Route path="*" element={<NotFoundPage />} />
          </Route>
        </Route>
      </Routes>
    </Suspense>
  )
}
