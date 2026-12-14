import { useQuery } from '@tanstack/react-query'
import { BookOpen, GraduationCap, Sparkles, Users } from 'lucide-react'
import { Area, AreaChart, Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { CHART, tooltipStyle } from '@/components/charts/theme'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { PageHeader, StatCard } from '@/components/ui/page'
import { get } from '@/hooks/queries'
import type { AdminDashboard } from '@/types/api'

export default function AdminDashboardPage() {
  const dash = useQuery({ queryKey: ['analytics', 'admin'], queryFn: () => get<AdminDashboard>('/admin/analytics') })
  const d = dash.data
  return (
    <>
      <PageHeader eyebrow="Administration" title="Platform overview" description="Live counts from the database." />
      {dash.isLoading && <SkeletonList rows={4} />}
      {dash.error && <ErrorState error={dash.error} onRetry={() => dash.refetch()} />}
      {d && (
        <div className="stagger space-y-6">
          <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
            <StatCard label="Students" value={d.students} hint={`${d.teachers} teachers · ${d.admins} admins`} icon={<Users />} />
            <StatCard label="Published courses" value={d.publishedCourses} hint={`${d.draftCourses} drafts · ${d.archivedCourses} archived`} accent="accent" icon={<BookOpen />} />
            <StatCard label="Enrollments" value={d.enrollments} hint={`${d.activeEnrollments} active · ${d.completedEnrollments} completed`} accent="emerald" icon={<GraduationCap />} />
            <StatCard label="AI generations" value={d.aiGenerations} hint={`${d.gradedAttempts} graded attempts`} accent="amber" icon={<Sparkles />} />
          </div>
          <div className="grid gap-6 lg:grid-cols-2">
            <Card>
              <CardHeader eyebrow="Growth" title="Enrollments per month" />
              <CardBody>
                {d.enrollmentsPerMonth.length === 0 ? <p className="py-10 text-center text-sm text-muted">No enrollment yet.</p> : (
                  <div className="h-60">
                    <ResponsiveContainer>
                      <AreaChart data={d.enrollmentsPerMonth} margin={{ left: -20, right: 8 }}>
                        <defs><linearGradient id="enr" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor={CHART.accent} stopOpacity={0.35} /><stop offset="100%" stopColor={CHART.accent} stopOpacity={0} /></linearGradient></defs>
                        <CartesianGrid stroke={CHART.grid} vertical={false} />
                        <XAxis dataKey="month" tick={CHART.tick} tickLine={false} axisLine={false} />
                        <YAxis allowDecimals={false} tick={CHART.tick} tickLine={false} axisLine={false} />
                        <Tooltip {...tooltipStyle} />
                        <Area type="monotone" dataKey="count" name="Enrollments" stroke={CHART.accent} strokeWidth={2.5} fill="url(#enr)" />
                      </AreaChart>
                    </ResponsiveContainer>
                  </div>
                )}
              </CardBody>
            </Card>
            <Card>
              <CardHeader eyebrow="Activity" title="Quiz attempts per day (30 days)" />
              <CardBody>
                {d.attemptsPerDay.length === 0 ? <p className="py-10 text-center text-sm text-muted">No attempt in the last 30 days.</p> : (
                  <div className="h-60">
                    <ResponsiveContainer>
                      <BarChart data={d.attemptsPerDay} margin={{ left: -20 }}>
                        <CartesianGrid stroke={CHART.grid} vertical={false} />
                        <XAxis dataKey="day" tick={CHART.tick} tickLine={false} axisLine={false} tickFormatter={(v) => String(v).slice(5)} />
                        <YAxis allowDecimals={false} tick={CHART.tick} tickLine={false} axisLine={false} />
                        <Tooltip {...tooltipStyle} cursor={{ fill: 'var(--surface-2)' }} />
                        <Bar dataKey="count" name="Attempts" fill={CHART.emerald} radius={[4, 4, 0, 0]} />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                )}
              </CardBody>
            </Card>
          </div>
          <Card>
            <CardHeader eyebrow="Popularity" title="Top courses" />
            <CardBody>
              <ol className="divide-y divide-line">
                {d.topCourses.map((c, i) => (
                  <li key={c.courseId} className="flex items-center gap-4 py-3">
                    <span className="numeric font-display text-2xl text-muted/60">{i + 1}</span>
                    <span className="flex-1"><span className="font-semibold">{c.title}</span><span className="block text-xs text-muted">{c.teacherName}</span></span>
                    <span className="numeric text-sm">{c.enrollments} enrollments</span>
                  </li>
                ))}
                {d.topCourses.length === 0 && <li className="py-4 text-sm text-muted">No course yet.</li>}
              </ol>
            </CardBody>
          </Card>
        </div>
      )}
    </>
  )
}
