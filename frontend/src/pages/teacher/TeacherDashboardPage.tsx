import { useQuery } from '@tanstack/react-query'
import { ArrowRight, ClipboardCheck, Library, Sparkles, Users } from 'lucide-react'
import { Link } from 'react-router'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { useAuth } from '@/auth/AuthContext'
import { CHART, tooltipStyle } from '@/components/charts/theme'
import { StatusBadge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { MasteryBar } from '@/components/ui/mastery'
import { PageHeader, StatCard } from '@/components/ui/page'
import { get } from '@/hooks/queries'
import { pct } from '@/lib/utils'
import type { TeacherDashboard } from '@/types/api'

export default function TeacherDashboardPage() {
  const { user } = useAuth()
  const dash = useQuery({ queryKey: ['analytics', 'teacher', null], queryFn: () => get<TeacherDashboard>('/teacher/analytics') })
  const d = dash.data
  return (
    <>
      <PageHeader eyebrow="Teaching" title={<>Good to see you, <em className="font-normal italic">{user?.firstName}</em>.</>}
        description="How your students are doing, and which objectives resist them."
        actions={<>
          <Button variant="outline" asChild><Link to="/teacher/ai-quiz"><Sparkles /> Generate a quiz</Link></Button>
          <Button asChild><Link to="/teacher/courses"><Library /> My courses</Link></Button>
        </>} />
      {dash.isLoading && <SkeletonList rows={4} />}
      {dash.error && <ErrorState error={dash.error} onRetry={() => dash.refetch()} />}
      {d && (
        <div className="stagger space-y-6">
          <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
            <StatCard label="Courses" value={d.courses} hint={`${d.publishedCourses} published`} icon={<Library />} />
            <StatCard label="Students" value={d.students} hint={`completion ${pct(d.completionRate)}`} accent="accent" icon={<Users />} />
            <StatCard label="Average score" value={pct(d.averageScore, 1)} hint={`${d.gradedAttempts} graded attempts`} accent="emerald" />
            <StatCard label="To grade" value={d.pendingReviews} hint={<Link to="/teacher/grading" className="text-accent hover:underline">open grading queue →</Link>} accent="amber" icon={<ClipboardCheck />} />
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

export function ScoreDistribution({ data }: { data: TeacherDashboard['scoreDistribution'] }) {
  return (
    <Card>
      <CardHeader eyebrow="Distribution" title="Students by average score" />
      <CardBody>
        {data.every((b) => !b.students) ? <p className="py-10 text-center text-sm text-muted">No graded attempt yet.</p> : (
          <div className="h-56">
            <ResponsiveContainer>
              <BarChart data={data} margin={{ left: -20 }}>
                <CartesianGrid stroke={CHART.grid} vertical={false} />
                <XAxis dataKey="band" tick={CHART.tick} tickLine={false} axisLine={false} />
                <YAxis allowDecimals={false} tick={CHART.tick} tickLine={false} axisLine={false} />
                <Tooltip {...tooltipStyle} cursor={{ fill: 'var(--surface-2)' }} />
                <Bar dataKey="students" name="Students" fill={CHART.accent} radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </CardBody>
    </Card>
  )
}

export function DifficultObjectives({ items }: { items: TeacherDashboard['difficultObjectives'] }) {
  return (
    <Card>
      <CardHeader eyebrow="Hardest first" title="Objective success rate" />
      <CardBody className="space-y-4">
        {items.length === 0 && <p className="text-sm text-muted">Appears once students answer questions tagged with objectives.</p>}
        {items.slice(0, 6).map((o) => (
          <div key={o.objectiveId}>
            <div className="mb-1.5 flex justify-between gap-2 text-sm">
              <span className="truncate"><span className="numeric mr-1.5 text-xs text-muted">{o.code}</span>{o.title}</span>
              <span className="numeric text-xs whitespace-nowrap">{pct(o.successRate)} · {o.students} students</span>
            </div>
            <MasteryBar value={Number(o.successRate) / 100} />
          </div>
        ))}
      </CardBody>
    </Card>
  )
}

export function CoursesOverview({ items }: { items: TeacherDashboard['coursesOverview'] }) {
  return (
    <Card>
      <CardHeader eyebrow="Per course" title="Course overview" />
      <CardBody className="overflow-x-auto">
        <table className="w-full text-sm">
          <thead><tr className="eyebrow border-b border-line text-left"><th className="py-2">Course</th><th>Status</th><th className="text-right">Students</th><th className="text-right">Avg progress</th><th className="text-right">Completion</th><th className="text-right">Avg score</th><th /></tr></thead>
          <tbody>
            {items.map((c) => (
              <tr key={c.courseId} className="border-b border-line last:border-0">
                <td className="py-3 font-semibold">{c.title}</td>
                <td><StatusBadge status={c.status} /></td>
                <td className="numeric text-right">{c.students}</td>
                <td className="numeric text-right">{pct(c.averageProgress)}</td>
                <td className="numeric text-right">{pct(c.completionRate)}</td>
                <td className="numeric text-right">{pct(c.averageScore, 1)}</td>
                <td className="text-right"><Button size="sm" variant="ghost" asChild><Link to={`/teacher/courses/${c.courseId}`}>Open <ArrowRight /></Link></Button></td>
              </tr>
            ))}
          </tbody>
        </table>
        {items.length === 0 && <p className="py-6 text-center text-sm text-muted">No course yet.</p>}
      </CardBody>
    </Card>
  )
}
