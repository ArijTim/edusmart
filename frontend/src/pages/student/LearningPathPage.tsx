import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Check, Lightbulb, RefreshCw, Route, Sparkles, X } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { toast } from 'sonner'
import { Badge, StatusBadge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { EmptyState, ErrorState, SkeletonList } from '@/components/ui/feedback'
import { Select } from '@/components/ui/form'
import { PageHeader } from '@/components/ui/page'
import { get, useEnrollments, useLearningPath } from '@/hooks/queries'
import { api, errorMessage, statusOf } from '@/lib/api'
import { formatDate, humanize } from '@/lib/utils'
import type { PerformanceExplanation, Recommendation } from '@/types/api'
import { REC_LINK } from './StudentDashboardPage'

export default function LearningPathPage() {
  const enrollments = useEnrollments()
  const active = enrollments.data?.filter((e) => e.status !== 'DROPPED') ?? []
  const [selected, setSelected] = useState<number | null>(null)
  const courseId = selected ?? active[0]?.courseId

  if (enrollments.isLoading) return <SkeletonList rows={4} />
  if (enrollments.error) return <ErrorState error={enrollments.error} onRetry={() => enrollments.refetch()} />
  return (
    <>
      <PageHeader eyebrow="Adaptive learning" title="Your learning path"
        description="Ranked activities generated from your mastery of each objective. Every item says why it is there."
        actions={active.length > 1 && (
          <Select aria-label="Course" value={courseId} onChange={(e) => setSelected(Number(e.target.value))}>
            {active.map((e) => <option key={e.courseId} value={e.courseId}>{e.courseTitle}</option>)}
          </Select>
        )} />
      {!courseId ? (
        <EmptyState icon={<Route />} title="No learning path yet" action={<Button asChild><Link to="/courses">Browse courses</Link></Button>}>
          Enroll in a course: your path is built from your lessons and quiz results.
        </EmptyState>
      ) : <PathView courseId={courseId} />}
    </>
  )
}

function PathView({ courseId }: { courseId: number }) {
  const qc = useQueryClient()
  const path = useLearningPath(courseId)
  const refresh = useMutation({
    mutationFn: () => api.post(`/me/courses/${courseId}/learning-path/refresh`).then((r) => r.data),
    onSuccess: (data) => { qc.setQueryData(['learning-path', courseId], data); toast.success('Learning path recomputed') },
    onError: (e) => toast.error(errorMessage(e)),
  })
  const update = useMutation({
    mutationFn: ({ id, status }: { id: number; status: 'COMPLETED' | 'DISMISSED' }) => api.patch(`/me/recommendations/${id}`, { status }),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['learning-path', courseId] }); qc.invalidateQueries({ queryKey: ['recommendations'] }) },
    onError: (e) => toast.error(errorMessage(e)),
  })

  return (
    <div className="grid gap-6 lg:grid-cols-[1.5fr_1fr]">
      <Card>
        <CardHeader eyebrow={path.data?.generatedAt ? `Updated ${formatDate(path.data.generatedAt, true)}` : 'Path'} title={path.data?.courseTitle}
          action={<Button variant="outline" size="sm" loading={refresh.isPending} onClick={() => refresh.mutate()}><RefreshCw /> Recompute</Button>} />
        <CardBody>
          {path.isLoading && <SkeletonList rows={3} />}
          {path.error && <ErrorState error={path.error} />}
          {path.data?.summary && <p className="mb-5 rounded-xl bg-surface-2 p-4 text-sm">{path.data.summary}</p>}
          {path.data?.items.length === 0 && <p className="text-sm text-muted">Nothing pending. Complete lessons or take a quiz to get new recommendations.</p>}
          <ol className="relative space-y-4 border-l-2 border-dashed border-line pl-6">
            {path.data?.items.map((r) => <PathItem key={r.id} rec={r} onUpdate={(status) => update.mutate({ id: r.id, status })} />)}
          </ol>
        </CardBody>
      </Card>
      <AiExplanation courseId={courseId} />
    </div>
  )
}

function PathItem({ rec, onUpdate }: { rec: Recommendation; onUpdate: (s: 'COMPLETED' | 'DISMISSED') => void }) {
  const dot = { HIGH: 'bg-rose', MEDIUM: 'bg-amber', LOW: 'bg-slate-ink' }[rec.priority]
  return (
    <li className="relative">
      <span className={`absolute top-5 -left-[31px] size-3 rounded-full ring-4 ring-surface ${dot}`} aria-hidden />
      <div className="rounded-xl border border-line p-4">
        <div className="flex flex-wrap items-center gap-2">
          <StatusBadge status={rec.priority} />
          <Badge>{humanize(rec.type)}</Badge>
          {rec.objectiveCode && <Badge tone="accent">{rec.objectiveCode}</Badge>}
          <span className="numeric ml-auto text-xs text-muted" title="Recommendation score (0–100)">score {Math.round(rec.score)}</span>
        </div>
        <Link to={REC_LINK(rec)} className="mt-2 block font-display text-lg font-semibold hover:text-accent">{rec.title}</Link>
        <p className="mt-1 text-sm text-muted"><span className="font-semibold text-ink">Why: </span>{rec.reason}</p>
        <div className="mt-3 flex gap-2">
          <Button size="sm" asChild><Link to={REC_LINK(rec)}>Open</Link></Button>
          <Button size="sm" variant="outline" onClick={() => onUpdate('COMPLETED')}><Check /> Done</Button>
          <Button size="sm" variant="ghost" onClick={() => onUpdate('DISMISSED')}><X /> Dismiss</Button>
        </div>
      </div>
    </li>
  )
}

function AiExplanation({ courseId }: { courseId: number }) {
  const [asked, setAsked] = useState(false)
  const q = useQuery({
    queryKey: ['ai-explanation', courseId],
    queryFn: () => get<PerformanceExplanation>('/me/ai/performance-explanation', { courseId }),
    enabled: asked,
    retry: false,
    staleTime: 300_000,
  })
  return (
    <Card className="h-fit overflow-hidden">
      <div className="ledger-grid bg-navy-950 px-6 py-5 text-white">
        <p className="eyebrow !text-emerald mb-1 flex items-center gap-1.5"><Sparkles className="size-3.5" /> AI study coach</p>
        <p className="font-display text-xl font-semibold">Understand your results</p>
        <p className="mt-1 text-sm text-slate-300">Generated from your aggregated scores only — no personal data is sent to the AI.</p>
      </div>
      <CardBody>
        {!asked && <Button className="w-full" onClick={() => setAsked(true)}><Lightbulb /> Explain my performance</Button>}
        {q.isLoading && <SkeletonList rows={2} />}
        {q.error && (
          <p className="rounded-xl bg-amber-soft p-4 text-sm text-[#92400e] dark:bg-amber/10 dark:text-amber">
            {statusOf(q.error) === 502 ? 'The AI assistant is temporarily unavailable. Your rule-based learning path on the left remains up to date.' : errorMessage(q.error)}
          </p>
        )}
        {q.data && (
          <div className="space-y-4 text-sm">
            <p className="leading-6">{q.data.summary}</p>
            <ExplanationList title="Strengths" items={q.data.strengths} tone="text-emerald" />
            <ExplanationList title="Focus areas" items={q.data.focusAreas} tone="text-amber" />
            <ExplanationList title="Study tips" items={q.data.studyTips} tone="text-accent" />
            <p className="eyebrow">Generated by {q.data.generatedBy}</p>
          </div>
        )}
      </CardBody>
    </Card>
  )
}

function ExplanationList({ title, items, tone }: { title: string; items: string[]; tone: string }) {
  if (!items?.length) return null
  return (
    <div>
      <p className={`eyebrow mb-1.5 ${tone}`}>{title}</p>
      <ul className="list-disc space-y-1 pl-5">{items.map((i) => <li key={i}>{i}</li>)}</ul>
    </div>
  )
}
