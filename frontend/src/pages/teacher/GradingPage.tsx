import { useQuery } from '@tanstack/react-query'
import { CheckCircle2, ClipboardCheck } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { Button } from '@/components/ui/button'
import { EmptyState, ErrorState, SkeletonList } from '@/components/ui/feedback'
import { Field, Input, Textarea } from '@/components/ui/form'
import { PageHeader } from '@/components/ui/page'
import { useApiMutation } from '@/hooks/mutate'
import { get } from '@/hooks/queries'
import { api } from '@/lib/api'
import { timeAgo } from '@/lib/utils'
import type { PendingAnswer } from '@/types/api'

export default function GradingPage() {
  const pending = useQuery({ queryKey: ['grading-pending'], queryFn: () => get<PendingAnswer[]>('/teacher/grading/pending') })
  return (
    <>
      <PageHeader eyebrow="Grading" title="Short answers to review"
        description="Answers that did not match an accepted answer exactly. Your grade updates the attempt score and the student's mastery." />
      {pending.isLoading && <SkeletonList rows={3} />}
      {pending.error && <ErrorState error={pending.error} onRetry={() => pending.refetch()} />}
      {pending.data?.length === 0 && <EmptyState icon={<CheckCircle2 />} title="Nothing to grade">All short answers have been reviewed.</EmptyState>}
      <div className="stagger space-y-4">{pending.data?.map((a) => <GradeCard key={a.answerId} a={a} />)}</div>
    </>
  )
}

function GradeCard({ a }: { a: PendingAnswer }) {
  const [points, setPoints] = useState<number>(0)
  const [feedback, setFeedback] = useState('')
  const grade = useApiMutation((body: { awardedPoints: number; feedback: string }) => api.post(`/teacher/grading/answers/${a.answerId}`, body),
    { invalidate: [['grading-pending'], ['analytics', 'teacher']], success: 'Answer graded' })
  const max = Number(a.points)
  return (
    <article className="rounded-2xl border border-line bg-surface p-5">
      <div className="flex flex-wrap items-center gap-2 text-xs text-muted">
        <ClipboardCheck className="size-4 text-amber" />
        <span className="font-semibold text-ink">{a.studentName}</span>·<span>{a.quizTitle}</span>·<span>{timeAgo(a.submittedAt)}</span>
        <Link to={`/teacher/attempts/${a.attemptId}`} className="ml-auto font-semibold text-accent hover:underline">Full attempt</Link>
      </div>
      <p className="mt-3 font-medium">{a.statement}</p>
      <div className="mt-3 grid gap-3 md:grid-cols-2">
        <div className="rounded-xl bg-surface-2 p-3"><p className="eyebrow mb-1">Student answer</p><p className="font-mono text-sm">{a.textAnswer || '—'}</p></div>
        <div className="rounded-xl bg-emerald-soft/60 p-3 dark:bg-emerald/10"><p className="eyebrow mb-1">Accepted answers</p><p className="text-sm">{a.acceptedAnswers.join(' · ') || '—'}</p></div>
      </div>
      <form className="mt-4 grid items-end gap-3 md:grid-cols-[10rem_1fr_auto]" onSubmit={(e) => { e.preventDefault(); grade.mutate({ awardedPoints: points, feedback }) }}>
        <Field label={`Points (max ${max})`}>{(p) => <Input {...p} type="number" min={0} max={max} step={0.25} value={points} onChange={(e) => setPoints(Number(e.target.value))} />}</Field>
        <Field label="Feedback for the student (optional)">{(p) => <Textarea {...p} className="min-h-10" rows={1} maxLength={1000} value={feedback} onChange={(e) => setFeedback(e.target.value)} />}</Field>
        <div className="flex gap-2">
          <Button type="button" variant="outline" onClick={() => setPoints(max)}>Full marks</Button>
          <Button type="submit" loading={grade.isPending} disabled={points < 0 || points > max}>Grade</Button>
        </div>
      </form>
    </article>
  )
}
