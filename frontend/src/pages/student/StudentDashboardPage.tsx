import { useQuery } from '@tanstack/react-query'
import { ArrowRight, Compass, Flame, Target, Timer, Trophy } from 'lucide-react'
import { Link } from 'react-router'
import { CartesianGrid, Line, LineChart, ReferenceLine, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { useAuth } from '@/auth/AuthContext'
import { CHART, tooltipStyle } from '@/components/charts/theme'
import { Badge, StatusBadge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { EmptyState, ErrorState, SkeletonList } from '@/components/ui/feedback'
import { MasteryBar, ProgressRing } from '@/components/ui/mastery'
import { PageHeader, StatCard } from '@/components/ui/page'
import { get } from '@/hooks/queries'
import { duration, formatDate, pct } from '@/lib/utils'
import type { Recommendation, StudentDashboard } from '@/types/api'

export default function StudentDashboardPage() {
  const { user } = useAuth()
  const dash = useQuery({ queryKey: ['analytics', 'me'], queryFn: () => get<StudentDashboard>('/me/analytics') })
  const recs = useQuery({ queryKey: ['recommendations'], queryFn: () => get<Recommendation[]>('/me/recommendations', { limit: 4 }) })
  const d = dash.data

  return (
    <>
      <PageHeader eyebrow={new Date().toLocaleDateString('en-GB', { weekday: 'long', day: 'numeric', month: 'long' })}
        title={<>Hello, <em className="font-normal italic">{user?.firstName}</em>.</>}
        description="Your progress, your weakest objectives and what to study next — computed from your own results."
        actions={<Button asChild variant="outline"><Link to="/courses"><Compass /> Browse courses</Link></Button>} />

      {dash.isLoading && <SkeletonList rows={4} />}
      {dash.error && <ErrorState error={dash.error} onRetry={() => dash.refetch()} />}
      {d && d.enrolledCourses === 0 && (
        <EmptyState icon={<Compass />} title="Your learning journey starts here"
          action={<Button asChild><Link to="/courses">Find a course <ArrowRight /></Link></Button>}>
          Enroll in a course: your dashboard fills up as you complete lessons and quizzes.
        </EmptyState>
      )}
      {d && d.enrolledCourses > 0 && (
        <div className="stagger space-y-6">
          <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
            <StatCard label="Active courses" value={d.activeCourses} hint={`${d.completedCourses} completed`} icon={<Flame />} />
            <StatCard label="Average progress" value={pct(d.averageProgress)} hint={`${d.lessonsCompleted} lessons done`} accent="accent" icon={<Target />} />
            <StatCard label="Quiz average" value={pct(d.quizAverage)} hint={d.gradedAttempts ? `pass rate ${pct(d.passRate)}` : 'no graded quiz yet'} accent="emerald" icon={<Trophy />} />
            <StatCard label="Time studied" value={duration(d.learningSeconds)} hint="measured on lesson pages" accent="amber" icon={<Timer />} />
          </div>

          <div className="grid gap-6 lg:grid-cols-[1.4fr_1fr]">
            <Card>
              <CardHeader eyebrow="Next steps" title="Recommended for you"
                action={<Button asChild variant="link" size="sm"><Link to="/learn/path">Full path <ArrowRight /></Link></Button>} />
              <CardBody>
                {recs.isLoading && <SkeletonList rows={2} />}
                {recs.data?.length === 0 && <p className="text-sm text-muted">No pending recommendation. Take a quiz to get personalised advice.</p>}
                <ol className="space-y-3">
                  {recs.data?.map((r, i) => <RecommendationRow key={r.id} rec={r} index={i + 1} />)}
                </ol>
              </CardBody>
            </Card>

            <Card>
              <CardHeader eyebrow="Knowledge gaps" title="Objectives to strengthen" />
              <CardBody className="space-y-4">
                {d.knowledgeGaps.length === 0 && <p className="text-sm text-muted">No gap detected yet. Gaps appear once quizzes assess your objectives.</p>}
                {d.knowledgeGaps.slice(0, 5).map((g) => (
                  <div key={g.objectiveId}>
                    <div className="mb-1.5 flex items-baseline justify-between gap-2 text-sm">
                      <span className="truncate"><span className="numeric mr-1.5 text-xs text-muted">{g.code}</span>{g.title}</span>
                      <span className="numeric text-xs font-semibold">{pct(g.mastery * 100)}</span>
                    </div>
                    <MasteryBar value={g.mastery} level={g.level} />
                  </div>
                ))}
              </CardBody>
            </Card>
          </div>

          <div className="grid gap-6 lg:grid-cols-[1.4fr_1fr]">
            <Card>
              <CardHeader eyebrow="Performance" title="Quiz score trend" />
              <CardBody>
                {d.trend.length === 0 ? <p className="py-10 text-center text-sm text-muted">Your graded quizzes will draw this curve.</p> : (
                  <div className="h-60">
                    <ResponsiveContainer>
                      <LineChart data={d.trend.map((t) => ({ ...t, date: formatDate(t.submittedAt) }))} margin={{ left: -20, right: 8 }}>
                        <CartesianGrid stroke={CHART.grid} vertical={false} />
                        <XAxis dataKey="date" tick={CHART.tick} tickLine={false} axisLine={false} />
                        <YAxis domain={[0, 100]} tick={CHART.tick} tickLine={false} axisLine={false} />
                        <ReferenceLine y={70} stroke={CHART.amber} strokeDasharray="4 4" />
                        <Tooltip {...tooltipStyle} formatter={(v) => [`${Number(v).toFixed(1)}%`, 'Score']}
                          labelFormatter={(_l, p) => p?.[0]?.payload?.quizTitle ?? ''} />
                        <Line type="monotone" dataKey="scorePercent" stroke={CHART.accent} strokeWidth={2.5} dot={{ r: 4, fill: CHART.accent }} />
                      </LineChart>
                    </ResponsiveContainer>
                  </div>
                )}
              </CardBody>
            </Card>
            <Card>
              <CardHeader eyebrow="Courses" title="Completion" />
              <CardBody className="space-y-4">
                {d.courses.map((c) => (
                  <Link key={c.courseId} to={`/learn/courses/${c.courseId}`} className="flex items-center gap-4 rounded-xl p-2 -m-2 hover:bg-surface-2">
                    <ProgressRing value={Number(c.progressPercent)} size={52} />
                    <span className="min-w-0 flex-1">
                      <span className="block truncate font-semibold">{c.title}</span>
                      <span className="text-xs text-muted">best quiz average {pct(c.bestQuizAverage)}</span>
                    </span>
                    <StatusBadge status={c.status} />
                  </Link>
                ))}
              </CardBody>
            </Card>
          </div>
        </div>
      )}
    </>
  )
}

const REC_LINK = (r: Recommendation) =>
  r.quizId ? `/quizzes/${r.quizId}` : r.lessonId ? `/learn/courses/${r.courseId}/lessons/${r.lessonId}` : `/learn/courses/${r.courseId}`

export function RecommendationRow({ rec, index }: { rec: Recommendation; index: number }) {
  return (
    <li className="flex gap-4 rounded-xl border border-line p-4">
      <span className="numeric font-display text-2xl leading-none text-muted/60">{String(index).padStart(2, '0')}</span>
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center gap-2">
          <Link to={REC_LINK(rec)} className="font-semibold hover:text-accent">{rec.title}</Link>
          <StatusBadge status={rec.priority} />
          {rec.objectiveCode && <Badge>{rec.objectiveCode}</Badge>}
        </div>
        <p className="mt-1 text-sm text-muted">{rec.reason}</p>
      </div>
    </li>
  )
}

export { REC_LINK }
