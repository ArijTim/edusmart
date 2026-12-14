import { useQuery } from '@tanstack/react-query'
import { BarChart3 } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { Bar, BarChart, Cell, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { CHART, tooltipStyle } from '@/components/charts/theme'
import { Badge, StatusBadge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { EmptyState, ErrorState, SkeletonList } from '@/components/ui/feedback'
import { MasteryBar } from '@/components/ui/mastery'
import { PageHeader, StatCard } from '@/components/ui/page'
import { get } from '@/hooks/queries'
import { formatDate, pct } from '@/lib/utils'
import type { AttemptListItem, Page, StudentDashboard } from '@/types/api'

const LEVEL_COLORS: Record<string, string> = { WEAK: CHART.rose, DEVELOPING: CHART.amber, PROFICIENT: CHART.emerald }

export default function ProgressPage() {
  const [page, setPage] = useState(0)
  const dash = useQuery({ queryKey: ['analytics', 'me'], queryFn: () => get<StudentDashboard>('/me/analytics') })
  const attempts = useQuery({ queryKey: ['my-attempts', page], queryFn: () => get<Page<AttemptListItem>>('/me/attempts', { page, size: 10 }) })
  const d = dash.data

  return (
    <>
      <PageHeader eyebrow="Progress" title="Results & mastery" description="Every number on this page comes from your own graded attempts." />
      {dash.isLoading && <SkeletonList rows={3} />}
      {dash.error && <ErrorState error={dash.error} onRetry={() => dash.refetch()} />}
      {d && (
        <div className="stagger space-y-6">
          <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
            <StatCard label="Graded attempts" value={d.gradedAttempts} />
            <StatCard label="Quiz average" value={pct(d.quizAverage, 1)} accent="accent" />
            <StatCard label="Pass rate" value={pct(d.passRate)} accent="emerald" />
            <StatCard label="Lessons completed" value={d.lessonsCompleted} accent="amber" />
          </div>
          <div className="grid gap-6 lg:grid-cols-[1fr_1.4fr]">
            <Card>
              <CardHeader eyebrow="Skill model" title="Objectives by level" />
              <CardBody>
                {d.skillLevels.every((l) => !l.count) ? <p className="py-8 text-center text-sm text-muted">No objective assessed yet.</p> : (
                  <div className="h-52">
                    <ResponsiveContainer>
                      <BarChart data={d.skillLevels} margin={{ left: -20 }}>
                        <XAxis dataKey="level" tick={CHART.tick} tickLine={false} axisLine={false} tickFormatter={(v) => String(v).toLowerCase()} />
                        <YAxis allowDecimals={false} tick={CHART.tick} tickLine={false} axisLine={false} />
                        <Tooltip {...tooltipStyle} cursor={{ fill: 'var(--surface-2)' }} />
                        <Bar dataKey="count" name="Objectives" radius={[6, 6, 0, 0]}>
                          {d.skillLevels.map((l) => <Cell key={l.level} fill={LEVEL_COLORS[l.level]} />)}
                        </Bar>
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                )}
              </CardBody>
            </Card>
            <Card>
              <CardHeader eyebrow="Weakest first" title="Knowledge gaps" />
              <CardBody className="space-y-4">
                {d.knowledgeGaps.length === 0 && <p className="text-sm text-muted">No gap — or no evidence yet.</p>}
                {d.knowledgeGaps.map((g) => (
                  <div key={g.objectiveId}>
                    <div className="mb-1.5 flex justify-between gap-2 text-sm">
                      <span><span className="numeric mr-1.5 text-xs text-muted">{g.code}</span>{g.title} <span className="text-xs text-muted">· {g.courseTitle}</span></span>
                      <span className="numeric text-xs">{pct(g.mastery * 100)} · {g.evidenceCount} answers</span>
                    </div>
                    <MasteryBar value={g.mastery} level={g.level} />
                  </div>
                ))}
              </CardBody>
            </Card>
          </div>
        </div>
      )}
      <Card className="mt-6">
        <CardHeader eyebrow="History" title="Quiz attempts" />
        <CardBody>
          {attempts.isLoading && <SkeletonList rows={3} />}
          {attempts.data?.content.length === 0 && <EmptyState icon={<BarChart3 />} title="No attempt yet">Your submitted quizzes will be listed here.</EmptyState>}
          {!!attempts.data?.content.length && (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead><tr className="eyebrow border-b border-line text-left"><th className="py-2">Quiz</th><th>Course</th><th>#</th><th>Status</th><th className="text-right">Score</th><th className="text-right">Submitted</th></tr></thead>
                <tbody>
                  {attempts.data.content.map((a) => (
                    <tr key={a.id} className="border-b border-line last:border-0 hover:bg-surface-2">
                      <td className="py-3"><Link to={`/attempts/${a.id}`} className="font-semibold hover:text-accent">{a.quizTitle}</Link></td>
                      <td className="text-muted">{a.courseTitle}</td>
                      <td className="numeric">{a.attemptNumber}</td>
                      <td><StatusBadge status={a.status} /></td>
                      <td className="numeric text-right">{a.scorePercent != null ? <Badge tone={a.passed ? 'emerald' : 'rose'}>{pct(a.scorePercent, 1)}</Badge> : '—'}</td>
                      <td className="numeric text-right text-muted">{formatDate(a.submittedAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {attempts.data.totalPages > 1 && (
                <div className="mt-4 flex justify-end gap-2">
                  <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button>
                  <Button size="sm" variant="outline" disabled={page + 1 >= attempts.data.totalPages} onClick={() => setPage(page + 1)}>Next</Button>
                </div>
              )}
            </div>
          )}
        </CardBody>
      </Card>
    </>
  )
}
