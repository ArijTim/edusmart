import { useState, type FormEvent } from 'react'
import { Button } from '@/components/ui/button'
import { Field, Input, Select, Textarea } from '@/components/ui/form'
import { useCategories } from '@/hooks/queries'
import type { CourseDifficulty, CourseRequest } from '@/types/api'

export function CourseForm({ initial, onSubmit, pending, errors = {}, submitLabel }: {
  initial?: Partial<CourseRequest>; onSubmit: (r: CourseRequest) => void; pending?: boolean
  errors?: Record<string, string>; submitLabel: string
}) {
  const categories = useCategories()
  const [f, setF] = useState<CourseRequest>({
    title: initial?.title ?? '', summary: initial?.summary ?? '', description: initial?.description ?? '',
    categoryId: initial?.categoryId ?? null, difficulty: initial?.difficulty ?? 'BEGINNER', language: initial?.language ?? 'en',
    prerequisiteIds: initial?.prerequisiteIds ?? [],
  })
  const [local, setLocal] = useState<Record<string, string>>({})
  const all = { ...errors, ...local }

  function submit(e: FormEvent) {
    e.preventDefault()
    const v: Record<string, string> = {}
    if (!f.title.trim()) v.title = 'A title is required'
    if (!f.summary.trim()) v.summary = 'A short summary is required'
    setLocal(v)
    if (!Object.keys(v).length) onSubmit({ ...f, title: f.title.trim(), summary: f.summary.trim() })
  }

  return (
    <form onSubmit={submit} noValidate className="space-y-4">
      <Field label="Title" error={all.title}>{(p) => <Input {...p} maxLength={200} value={f.title} onChange={(e) => setF({ ...f, title: e.target.value })} />}</Field>
      <Field label="Summary" error={all.summary} hint="One or two sentences shown on the course card">
        {(p) => <Textarea {...p} maxLength={500} className="min-h-20" value={f.summary} onChange={(e) => setF({ ...f, summary: e.target.value })} />}
      </Field>
      <Field label="Description (Markdown)" error={all.description}>
        {(p) => <Textarea {...p} className="min-h-32 font-mono text-[0.85rem]" value={f.description} onChange={(e) => setF({ ...f, description: e.target.value })} />}
      </Field>
      <div className="grid gap-4 sm:grid-cols-3">
        <Field label="Category">
          {(p) => (
            <Select {...p} value={f.categoryId ?? ''} onChange={(e) => setF({ ...f, categoryId: e.target.value ? Number(e.target.value) : null })}>
              <option value="">None</option>
              {categories.data?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </Select>
          )}
        </Field>
        <Field label="Level">
          {(p) => (
            <Select {...p} value={f.difficulty} onChange={(e) => setF({ ...f, difficulty: e.target.value as CourseDifficulty })}>
              <option value="BEGINNER">Beginner</option><option value="INTERMEDIATE">Intermediate</option><option value="ADVANCED">Advanced</option>
            </Select>
          )}
        </Field>
        <Field label="Language">{(p) => <Input {...p} maxLength={10} value={f.language} onChange={(e) => setF({ ...f, language: e.target.value })} />}</Field>
      </div>
      <div className="flex justify-end"><Button type="submit" loading={pending}>{submitLabel}</Button></div>
    </form>
  )
}
