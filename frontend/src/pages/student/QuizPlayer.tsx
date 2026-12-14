import { ArrowLeft, ArrowRight, Clock, Send } from 'lucide-react'
import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { Button } from '@/components/ui/button'
import { ConfirmDialog } from '@/components/ui/dialog'
import { Textarea } from '@/components/ui/form'
import { cn, humanize } from '@/lib/utils'
import type { AnswerSubmission, AttemptStart, DeliveredQuestion } from '@/types/api'

export interface AnswerDraft { selected: number[]; text: string }

/** Remaining whole seconds before expiresAt (null = untimed). */
export function remainingSeconds(expiresAt: string | undefined, now = Date.now()): number | null {
  if (!expiresAt) return null
  return Math.max(0, Math.floor((new Date(expiresAt).getTime() - now) / 1000))
}

export function toSubmission(questions: DeliveredQuestion[], answers: Record<number, AnswerDraft>): AnswerSubmission[] {
  return questions.map((q) => {
    const a = answers[q.id]
    return q.type === 'SHORT_ANSWER'
      ? { questionId: q.id, textAnswer: a?.text ?? '' }
      : { questionId: q.id, selectedOptionIds: a?.selected ?? [] }
  })
}

const isAnswered = (q: DeliveredQuestion, a?: AnswerDraft) =>
  !!a && (q.type === 'SHORT_ANSWER' ? a.text.trim().length > 0 : a.selected.length > 0)

/**
 * Pure quiz-taking UI: it only knows the delivery payload (no answer key exists client-side)
 * and reports the answers through onSubmit. Grading happens on the server.
 */
export function QuizPlayer({ start, onSubmit, submitting, initialAnswers, onAnswersChange }: {
  start: AttemptStart
  onSubmit: (answers: AnswerSubmission[]) => void
  submitting?: boolean
  initialAnswers?: Record<number, AnswerDraft>
  onAnswersChange?: (a: Record<number, AnswerDraft>) => void
}) {
  const questions = start.quiz.questions
  const [answers, setAnswers] = useState<Record<number, AnswerDraft>>(initialAnswers ?? {})
  const [index, setIndex] = useState(0)
  const [confirm, setConfirm] = useState(false)
  const [left, setLeft] = useState(() => remainingSeconds(start.expiresAt))
  const submitted = useRef(false)

  const submit = useCallback(() => {
    if (submitted.current) return
    submitted.current = true
    onSubmit(toSubmission(questions, answers))
  }, [answers, onSubmit, questions])

  // Countdown; auto-submit at zero (the server also tolerates a 30 s grace for network latency).
  useEffect(() => {
    if (!start.expiresAt) return
    const t = setInterval(() => setLeft(remainingSeconds(start.expiresAt)), 1000)
    return () => clearInterval(t)
  }, [start.expiresAt])
  useEffect(() => { if (left === 0) submit() }, [left, submit])

  const update = (q: DeliveredQuestion, next: AnswerDraft) => {
    const all = { ...answers, [q.id]: next }
    setAnswers(all)
    onAnswersChange?.(all)
  }
  const answered = useMemo(() => questions.filter((q) => isAnswered(q, answers[q.id])).length, [questions, answers])
  const q = questions[index]
  const a = answers[q.id] ?? { selected: [], text: '' }
  const multi = q.type === 'MULTIPLE_SELECT'

  return (
    <div className="grid gap-8 lg:grid-cols-[1fr_15rem]">
      <section aria-labelledby="question-title" className="animate-rise">
        <div className="mb-6 flex items-center justify-between">
          <p className="eyebrow">Question {index + 1} of {questions.length} · {humanize(q.type)} · {q.points} pt</p>
          {left != null && (
            <p role="timer" aria-live="off" className={cn('numeric flex items-center gap-1.5 rounded-full px-3 py-1 text-sm font-semibold',
              left <= 60 ? 'bg-rose-soft text-rose' : 'bg-surface-2')}>
              <Clock className="size-4" />{String(Math.floor(left / 60)).padStart(2, '0')}:{String(left % 60).padStart(2, '0')}
            </p>
          )}
        </div>
        <h2 id="question-title" className="text-2xl leading-snug font-semibold md:text-3xl">{q.statement}</h2>
        {multi && <p className="mt-2 text-sm text-muted">Select every correct answer.</p>}

        <div className="mt-8 space-y-3">
          {q.type === 'SHORT_ANSWER' ? (
            <Textarea aria-label="Your answer" placeholder="Type a short answer…" value={a.text} maxLength={2000}
              onChange={(e) => update(q, { ...a, text: e.target.value })} />
          ) : (
            <div role={multi ? 'group' : 'radiogroup'} aria-labelledby="question-title" className="space-y-3">
              {q.options.map((o, i) => {
                const checked = a.selected.includes(o.id)
                return (
                  <label key={o.id} className={cn('flex cursor-pointer items-center gap-4 rounded-xl border-2 bg-surface px-5 py-4 transition-colors',
                    checked ? 'border-accent bg-accent-soft/50 dark:bg-accent/10' : 'border-line hover:border-accent/40')}>
                    <input type={multi ? 'checkbox' : 'radio'} name={`q-${q.id}`} className="sr-only" checked={checked}
                      onChange={() => update(q, { ...a, selected: multi ? (checked ? a.selected.filter((x) => x !== o.id) : [...a.selected, o.id]) : [o.id] })} />
                    <span className={cn('numeric grid size-8 shrink-0 place-items-center rounded-lg border text-sm font-semibold',
                      checked ? 'border-accent bg-accent text-white' : 'border-line text-muted')}>{String.fromCharCode(65 + i)}</span>
                    <span className="text-[0.98rem]">{o.text}</span>
                  </label>
                )
              })}
            </div>
          )}
        </div>

        <div className="mt-10 flex items-center justify-between">
          <Button variant="outline" disabled={index === 0} onClick={() => setIndex(index - 1)}><ArrowLeft /> Previous</Button>
          {index < questions.length - 1
            ? <Button onClick={() => setIndex(index + 1)}>Next <ArrowRight /></Button>
            : <Button variant="success" onClick={() => setConfirm(true)} loading={submitting}><Send /> Submit</Button>}
        </div>
      </section>

      <aside className="h-fit rounded-2xl border border-line bg-surface p-5 lg:sticky lg:top-20">
        <p className="eyebrow mb-3">Answered {answered}/{questions.length}</p>
        <div className="grid grid-cols-5 gap-2">
          {questions.map((qq, i) => (
            <button key={qq.id} onClick={() => setIndex(i)} aria-label={`Go to question ${i + 1}`} aria-current={i === index}
              className={cn('numeric aspect-square rounded-lg border text-sm font-semibold',
                i === index ? 'border-navy-950 bg-navy-950 text-white dark:border-accent dark:bg-accent'
                  : isAnswered(qq, answers[qq.id]) ? 'border-accent/40 bg-accent-soft text-[#1d4ed8] dark:bg-accent/15 dark:text-accent' : 'border-line text-muted')}>
              {i + 1}
            </button>
          ))}
        </div>
        <Button variant="success" className="mt-5 w-full" onClick={() => setConfirm(true)} loading={submitting}><Send /> Submit quiz</Button>
      </aside>

      <ConfirmDialog open={confirm} onOpenChange={setConfirm} title="Submit your answers?" confirmLabel="Submit now"
        description={answered < questions.length ? `${questions.length - answered} question(s) are unanswered and will score 0.` : 'All questions are answered. You cannot change them after submitting.'}
        loading={submitting} onConfirm={() => { setConfirm(false); submit() }} />
    </div>
  )
}
