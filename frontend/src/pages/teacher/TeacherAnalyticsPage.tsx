import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Select } from '@/components/ui/form'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { PageHeader, StatCard } from '@/components/ui/page'
import { get } from '@/hooks/queries'
import { pct } from '@/lib/utils'
import type { CourseCard, Page, TeacherDashboard } from '@/types/api'
import { CoursesOverview, DifficultObjectives, ScoreDistribution } from './TeacherDashboardPage'

export default function TeacherAnalyticsPage() {
  const [courseId, setCourseId] = useState<number | null>(null)
  const courses = useQuery({ queryKey: ['teacher-courses'], queryFn: () => get<Page<CourseCard>>('/teacher/courses', { size: 100 }) })
  const dash = useQuery({
    queryKey: ['analytics', 'teacher', courseId],
    queryFn: () => get<TeacherDashboard>('/teacher/analytics', courseId ? { courseId } : undefined),
  })
  const d = dash.data
  return (
    <>
      <PageHeader eyebrow="Analytics" title="Class performance" description="Aggregated from real enrollments and graded attempts."
        actions={
          <Select aria-label="Course filter" value={courseId ?? ''} onChange={(e) => setCourseId(e.target.value ? Number(e.target.value) : null)}>
            <option value="">All my courses</option>
            {courses.data?.content.map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
          </Select>
        } />
      {dash.isLoading && <SkeletonList rows={4} />}
      {dash.error && <ErrorState error={dash.error} onRetry={() => dash.refetch()} />}
      {d && (
        <div className="stagger space-y-6">
          <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
            <StatCard label="Students" value={d.students} hint={`${d.enrollments} enrollments`} />
            <StatCard label="Completion rate" value={pct(d.completionRate)} accent="emerald" />
            <StatCard label="Average score" value={pct(d.averageScore, 1)} hint={`${d.gradedAttempts} graded attempts`} accent="accent" />
            <StatCard label="Pending reviews" value={d.pendingReviews} accent="amber" />
          </div>
          <div className="grid gap-6 lg:grid-cols-2">
            <ScoreDistribution data={d.scoreDistribution} />
            <DifficultObjectives items={d.difficultObjectives} />
          </div>
          <CoursesOverview items={d.coursesOverview} />
        </div>
      )}
    </>
  )
}
