import { Plus, X } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Button } from '@/components/ui/button'
import { Field, Input, Select, Textarea } from '@/components/ui/form'
import { cn } from '@/lib/utils'
import type { Difficulty, EditorQuestion, Objective, OptionInput, QuestionRequest, QuestionType } from '@/types/api'

const DEFAULT_OPTIONS: Record<QuestionType, OptionInput[]> = {
  SINGLE_CHOICE: [{ text: '', correct: true }, { text: '', correct: false }, { text: '', correct: false }],
  MULTIPLE_SELECT: [{ text: '', correct: true }, { text: '', correct: true }, { text: '', correct: false }],
  TRUE_FALSE: [{ text: 'True', correct: true }, { text: 'False', correct: false }],
  SHORT_ANSWER: [{ text: '', correct: true }],
}

/** Client-side mirror of the server's QuestionValidator, for instant feedback (the server stays authoritative). */
export function validateQuestion(q: QuestionRequest): string[] {
  const errors: string[] = []
  if (!q.statement.trim()) errors.push('The statement is required')
  const opts = q.options.filter((o) => o.text.trim())
  const correct = opts.filter((o) => o.correct).length
  if (new Set(opts.map((o) => o.text.trim().toLowerCase())).size !== opts.length) errors.push('Options must be distinct')
  switch (q.type) {
    case 'SINGLE_CHOICE':
      if (opts.length < 2) errors.push('At least 2 options')
      if (correct !== 1) errors.push('Exactly one correct option')
      break
    case 'MULTIPLE_SELECT':
      if (opts.length < 2) errors.push('At least 2 options')
      if (correct < 1) errors.push('At least one correct option')
      break
    case 'TRUE_FALSE':
      if (correct !== 1) errors.push('Choose whether True or False is correct')
      break
    case 'SHORT_ANSWER':
      if (opts.length < 1) errors.push('At least one accepted answer')
      break
  }
  return errors
}

export function QuestionForm({ question, objectives, onSubmit, pending, serverError }: {
  question?: EditorQuestion; objectives: Objective[]; onSubmit: (q: QuestionRequest) => void; pending?: boolean; serverError?: string
}) {
  const [q, setQ] = useState<QuestionRequest>({
    type: question?.type ?? 'SINGLE_CHOICE', statement: question?.statement ?? '', explanation: question?.explanation ?? '',
    difficulty: question?.difficulty ?? 'MEDIUM', points: Number(question?.points ?? 1), objectiveId: question?.objective?.id ?? null,
    options: question ? question.options.map((o) => ({ text: o.text, correct: o.correct })) : DEFAULT_OPTIONS.SINGLE_CHOICE,
  })
  const [errors, setErrors] = useState<string[]>([])
  const setOption = (i: number, patch: Partial<OptionInput>) => setQ({ ...q, options: q.options.map((o, j) => (j === i ? { ...o, ...patch } : o)) })
  const markCorrect = (i: number) => setQ({
    ...q, options: q.options.map((o, j) => q.type === 'MULTIPLE_SELECT' ? (j === i ? { ...o, correct: !o.correct } : o) : { ...o, correct: j === i }),
  })
  const submit = (e: FormEvent) => {
    e.preventDefault()
    const cleaned = { ...q, statement: q.statement.trim(), options: q.options.filter((o) => o.text.trim()).map((o) => ({ ...o, text: o.text.trim() })) }
    const v = validateQuestion(cleaned)
    setErrors(v)
    if (!v.length) onSubmit(cleaned)
  }
  const shortAnswer = q.type === 'SHORT_ANSWER'

  return (
    <form onSubmit={submit} className="space-y-4">
      <div className="grid gap-4 sm:grid-cols-4">
        <Field label="Type" className="sm:col-span-2">{(p) => (
          <Select {...p} value={q.type} onChange={(e) => { const t = e.target.value as QuestionType; setQ({ ...q, type: t, options: DEFAULT_OPTIONS[t] }) }}>
            <option value="SINGLE_CHOICE">Single choice</option><option value="MULTIPLE_SELECT">Multiple select</option>
            <option value="TRUE_FALSE">True / false</option><option value="SHORT_ANSWER">Short answer</option>
          </Select>
        )}</Field>
        <Field label="Difficulty">{(p) => (
          <Select {...p} value={q.difficulty} onChange={(e) => setQ({ ...q, difficulty: e.target.value as Difficulty })}>
            <option value="EASY">Easy</option><option value="MEDIUM">Medium</option><option value="HARD">Hard</option>
          </Select>
        )}</Field>
        <Field label="Points">{(p) => <Input {...p} type="number" min={0.5} max={100} step={0.5} value={q.points} onChange={(e) => setQ({ ...q, points: Number(e.target.value) })} />}</Field>
      </div>
      <Field label="Statement">{(p) => <Textarea {...p} className="min-h-24" maxLength={2000} value={q.statement} onChange={(e) => setQ({ ...q, statement: e.target.value })} />}</Field>
      <Field label="Learning objective" hint="Tagging lets the adaptive engine update mastery for this objective">{(p) => (
        <Select {...p} value={q.objectiveId ?? ''} onChange={(e) => setQ({ ...q, objectiveId: e.target.value ? Number(e.target.value) : null })}>
          <option value="">None</option>
          {objectives.map((o) => <option key={o.id} value={o.id}>{o.code} · {o.title}</option>)}
        </Select>
      )}</Field>

      <fieldset>
        <legend className="mb-2 text-sm font-semibold">{shortAnswer ? 'Accepted answers (case and spacing are ignored)' : 'Options — click the letter to mark the correct one(s)'}</legend>
        <div className="space-y-2">
          {q.options.map((o, i) => (
            <div key={i} className="flex items-center gap-2">
              {!shortAnswer && (
                <button type="button" onClick={() => markCorrect(i)} aria-pressed={o.correct} aria-label={`Mark option ${i + 1} as correct`}
                  className={cn('numeric grid size-9 shrink-0 place-items-center rounded-lg border text-sm font-semibold',
                    o.correct ? 'border-emerald bg-emerald text-white' : 'border-line text-muted hover:border-emerald')}>
                  {String.fromCharCode(65 + i)}
                </button>
              )}
              <Input aria-label={`Option ${i + 1}`} value={o.text} disabled={q.type === 'TRUE_FALSE'} maxLength={500}
                onChange={(e) => setOption(i, { text: e.target.value })} />
              {q.type !== 'TRUE_FALSE' && q.options.length > 1 && (
                <Button type="button" size="icon" variant="ghost" onClick={() => setQ({ ...q, options: q.options.filter((_, j) => j !== i) })} aria-label={`Remove option ${i + 1}`}><X /></Button>
              )}
            </div>
          ))}
        </div>
        {q.type !== 'TRUE_FALSE' && q.options.length < (shortAnswer ? 10 : 8) && (
          <Button type="button" size="sm" variant="ghost" className="mt-2" onClick={() => setQ({ ...q, options: [...q.options, { text: '', correct: shortAnswer }] })}><Plus /> Add {shortAnswer ? 'accepted answer' : 'option'}</Button>
        )}
      </fieldset>
      <Field label="Explanation (shown after submission if enabled)">{(p) => <Textarea {...p} className="min-h-20" maxLength={2000} value={q.explanation} onChange={(e) => setQ({ ...q, explanation: e.target.value })} />}</Field>
      {(errors.length > 0 || serverError) && (
        <ul role="alert" className="list-disc rounded-lg bg-rose-soft py-2 pr-3 pl-7 text-sm text-rose dark:bg-rose/10">
          {errors.map((e) => <li key={e}>{e}</li>)}{serverError && <li>{serverError}</li>}
        </ul>
      )}
      <div className="flex justify-end"><Button type="submit" loading={pending}>Save question</Button></div>
    </form>
  )
}
