import { CheckCircle2, CircleDashed, XCircle } from 'lucide-react'
import { Badge, StatusBadge } from '@/components/ui/badge'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { MasteryBar } from '@/components/ui/mastery'
import { cn, formatDate, humanize, pct } from '@/lib/utils'
import type { AttemptResult, QuestionResult } from '@/types/api'

export function ScoreHero({ r }: { r: AttemptResult }) {
  const pending = r.status === 'PENDING_REVIEW'
  return (
    <section className={cn('ledger-grid relative overflow-hidden rounded-3xl p-8 text-white md:p-10',
      pending ? 'bg-navy-900' : r.passed ? 'bg-[#064e3b]' : 'bg-navy-950')}>
      <p className="eyebrow !text-white/70">{r.courseTitle} · attempt {r.attemptNumber}{r.late ? ' · submitted late' : ''}</p>
      <h1 className="mt-2 text-3xl font-semibold md:text-4xl">{r.quizTitle}</h1>
      <div className="mt-6 flex flex-wrap items-end gap-8">
        <p className="numeric text-6xl leading-none font-semibold md:text-7xl">{pct(r.scorePercent, 1)}</p>
        <div className="space-y-1 pb-1 text-sm text-white/80">
          <p className="numeric">{Number(r.earnedPoints ?? 0)} / {Number(r.maxPoints ?? 0)} points · pass mark {r.passingScore}%</p>
          <p>{pending ? 'Some short answers await your teacher’s review: the score may increase.'
            : r.passed ? 'Passed — well done.' : 'Not passed yet. Your learning path has been updated.'}</p>
          <p className="text-white/60">Submitted {formatDate(r.submittedAt, true)}</p>
        </div>
      </div>
    </section>
  )
}

export function ObjectiveBreakdown({ r }: { r: AttemptResult }) {
  if (!r.objectives.length) return null
  return (
    <Card>
      <CardHeader eyebrow="Diagnosis" title="Score per learning objective" />
      <CardBody className="space-y-4">
        {r.objectives.map((o) => (
          <div key={o.objectiveId}>
            <div className="mb-1.5 flex justify-between text-sm">
              <span><span className="numeric mr-1.5 text-xs text-muted">{o.code}</span>{o.title}</span>
              <span className="numeric text-xs">{Number(o.earned)}/{Number(o.possible)} · {pct(o.percent)}</span>
            </div>
            <MasteryBar value={Number(o.percent) / 100} />
          </div>
        ))}
      </CardBody>
    </Card>
  )
}

export function QuestionReview({ q, index, revealed }: { q: QuestionResult; index: number; revealed: boolean }) {
  const icon = q.gradingStatus === 'PENDING_REVIEW' ? <CircleDashed className="size-5 text-amber" aria-label="Awaiting review" />
    : q.correct ? <CheckCircle2 className="size-5 text-emerald" aria-label="Correct" />
    : <XCircle className="size-5 text-rose" aria-label="Incorrect" />
  return (
    <li className="rounded-2xl border border-line bg-surface p-5">
      <div className="flex items-start gap-3">
        {icon}
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-2">
            <span className="eyebrow">Q{index + 1} · {humanize(q.type)}</span>
            {q.objective && <Badge tone="accent">{q.objective.code}</Badge>}
            {q.gradingStatus !== 'AUTO_GRADED' && <StatusBadge status={q.gradingStatus} />}
            <span className="numeric ml-auto text-sm font-semibold">{Number(q.awardedPoints)}/{Number(q.points)}</span>
          </div>
          <p className="mt-2 font-medium">{q.statement}</p>
          {q.type === 'SHORT_ANSWER' ? (
            <div className="mt-3 space-y-1 text-sm">
              <p>Your answer: <span className="font-mono">{q.textAnswer || '—'}</span></p>
              {revealed && q.acceptedAnswers?.length ? <p className="text-muted">Accepted: {q.acceptedAnswers.join(' · ')}</p> : null}
            </div>
          ) : (
            <ul className="mt-3 space-y-1.5">
              {q.options.map((o) => {
                const chosen = q.selectedOptionIds?.includes(o.id)
                return (
                  <li key={o.id} className={cn('flex items-center gap-2 rounded-lg px-3 py-1.5 text-sm',
                    o.correct === true && 'bg-emerald-soft/70 dark:bg-emerald/10',
                    chosen && o.correct === false && 'bg-rose-soft/70 dark:bg-rose/10')}>
                    <span className={cn('size-2 rounded-full', chosen ? 'bg-navy-950 dark:bg-accent' : 'bg-line')} aria-hidden />
                    <span className="flex-1">{o.text}</span>
                    {chosen && <span className="eyebrow">your choice</span>}
                  </li>
                )
              })}
            </ul>
          )}
          {q.feedback && <p className="mt-3 rounded-lg bg-accent-soft/60 p-3 text-sm dark:bg-accent/10"><span className="font-semibold">Teacher feedback: </span>{q.feedback}</p>}
          {revealed && q.explanation && <p className="mt-3 border-l-2 border-emerald pl-3 text-sm text-muted">{q.explanation}</p>}
        </div>
      </div>
    </li>
  )
}
