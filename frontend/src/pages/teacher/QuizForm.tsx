import { useState, type FormEvent } from 'react'
import { Button } from '@/components/ui/button'
import { Checkbox, Field, Input, Select, Textarea } from '@/components/ui/form'
import type { CourseContent, Difficulty, QuizKind, QuizRequest } from '@/types/api'

export function QuizForm({ initial, content, onSubmit, pending, errors = {}, submitLabel, locked }: {
  initial?: Partial<QuizRequest>; content?: CourseContent; onSubmit: (r: QuizRequest) => void; pending?: boolean
  errors?: Record<string, string>; submitLabel: string; locked?: boolean
}) {
  const [f, setF] = useState<QuizRequest>({
    title: initial?.title ?? '', description: initial?.description ?? '', moduleId: initial?.moduleId ?? null, lessonId: initial?.lessonId ?? null,
    kind: initial?.kind ?? 'FORMATIVE', difficulty: initial?.difficulty ?? 'MEDIUM', durationMinutes: initial?.durationMinutes ?? null,
    passingScore: initial?.passingScore ?? 70, maxAttempts: initial?.maxAttempts ?? 3,
    shuffleQuestions: initial?.shuffleQuestions ?? false, showAnswersAfterSubmit: initial?.showAnswersAfterSubmit ?? true,
  })
  const num = (v: string) => (v === '' ? null : Number(v))
  const submit = (e: FormEvent) => { e.preventDefault(); onSubmit({ ...f, title: f.title.trim() }) }
  const lessons = content?.modules.find((m) => m.id === f.moduleId)?.lessons ?? []

  return (
    <form onSubmit={submit} noValidate className="space-y-4">
      <Field label="Title" error={errors.title}>{(p) => <Input {...p} maxLength={200} value={f.title} onChange={(e) => setF({ ...f, title: e.target.value })} />}</Field>
      <Field label="Description" error={errors.description}>{(p) => <Textarea {...p} className="min-h-20" maxLength={2000} value={f.description} onChange={(e) => setF({ ...f, description: e.target.value })} />}</Field>
      {content && (
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Module (optional)">{(p) => (
            <Select {...p} value={f.moduleId ?? ''} onChange={(e) => setF({ ...f, moduleId: num(e.target.value), lessonId: null })}>
              <option value="">Whole course</option>
              {content.modules.map((m) => <option key={m.id} value={m.id}>{m.title}</option>)}
            </Select>
          )}</Field>
          <Field label="Lesson (optional)">{(p) => (
            <Select {...p} value={f.lessonId ?? ''} disabled={!f.moduleId} onChange={(e) => setF({ ...f, lessonId: num(e.target.value) })}>
              <option value="">—</option>
              {lessons.map((l) => <option key={l.id} value={l.id}>{l.title}</option>)}
            </Select>
          )}</Field>
        </div>
      )}
      <div className="grid gap-4 sm:grid-cols-3">
        <Field label="Kind">{(p) => (
          <Select {...p} value={f.kind} onChange={(e) => setF({ ...f, kind: e.target.value as QuizKind })}>
            <option value="FORMATIVE">Formative (practice)</option><option value="SUMMATIVE">Summative (graded)</option>
          </Select>
        )}</Field>
        <Field label="Difficulty">{(p) => (
          <Select {...p} value={f.difficulty} onChange={(e) => setF({ ...f, difficulty: e.target.value as Difficulty })}>
            <option value="EASY">Easy</option><option value="MEDIUM">Medium</option><option value="HARD">Hard</option>
          </Select>
        )}</Field>
        <Field label="Duration (min)" hint="Empty = untimed" error={errors.durationMinutes}>{(p) => (
          <Input {...p} type="number" min={1} max={300} value={f.durationMinutes ?? ''} onChange={(e) => setF({ ...f, durationMinutes: num(e.target.value) })} />
        )}</Field>
        <Field label="Passing score (%)" error={errors.passingScore}>{(p) => (
          <Input {...p} type="number" min={0} max={100} value={f.passingScore} onChange={(e) => setF({ ...f, passingScore: Number(e.target.value) })} />
        )}</Field>
        <Field label="Max attempts" error={errors.maxAttempts}>{(p) => (
          <Input {...p} type="number" min={1} max={20} disabled={locked} value={f.maxAttempts} onChange={(e) => setF({ ...f, maxAttempts: Number(e.target.value) })} />
        )}</Field>
      </div>
      <div className="flex flex-wrap gap-6">
        <Checkbox label="Shuffle questions" checked={f.shuffleQuestions} onChange={(e) => setF({ ...f, shuffleQuestions: e.target.checked })} />
        <Checkbox label="Show correct answers after submission" checked={f.showAnswersAfterSubmit} onChange={(e) => setF({ ...f, showAnswersAfterSubmit: e.target.checked })} />
      </div>
      <div className="flex justify-end"><Button type="submit" loading={pending} disabled={!f.title.trim()}>{submitLabel}</Button></div>
    </form>
  )
}
