import { Pencil, Plus, Target, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { ConfirmDialog, Dialog } from '@/components/ui/dialog'
import { EmptyState } from '@/components/ui/feedback'
import { Checkbox, Field, Input, Textarea } from '@/components/ui/form'
import { useApiMutation } from '@/hooks/mutate'
import { api, fieldErrors } from '@/lib/api'
import type { CourseContent, Objective } from '@/types/api'

export function ObjectivesTab({ content }: { content: CourseContent }) {
  const [editing, setEditing] = useState<Objective | 'new' | null>(null)
  const [deleting, setDeleting] = useState<Objective | null>(null)
  const remove = useApiMutation((id: number) => api.delete(`/teacher/objectives/${id}`),
    { invalidate: [['content', content.courseId], ['course', content.courseId]], success: 'Objective deleted', onSuccess: () => setDeleting(null) })
  const byId = new Map(content.objectives.map((o) => [o.id, o]))

  return (
    <div>
      <div className="mb-4 flex items-center justify-between gap-4">
        <p className="max-w-2xl text-sm text-muted">
          Objectives are the unit of the adaptive engine: questions and lessons are tagged with them, mastery is tracked per objective,
          and prerequisites decide what a struggling student is sent back to.
        </p>
        <Button onClick={() => setEditing('new')}><Plus /> New objective</Button>
      </div>
      {content.objectives.length === 0 && <EmptyState icon={<Target />} title="No learning objective">Add objectives such as “OOP-1 · Explain encapsulation”.</EmptyState>}
      <div className="grid gap-3 md:grid-cols-2">
        {content.objectives.map((o) => (
          <article key={o.id} className="rounded-2xl border border-line bg-surface p-5">
            <div className="flex items-start gap-3">
              <span className="numeric rounded-lg bg-navy-950 px-2 py-1 text-xs font-semibold text-white dark:bg-accent">{o.code}</span>
              <div className="min-w-0 flex-1">
                <h3 className="font-semibold">{o.title}</h3>
                {o.description && <p className="mt-1 text-sm text-muted">{o.description}</p>}
              </div>
              <Button size="icon" variant="ghost" className="size-8" onClick={() => setEditing(o)} aria-label={`Edit ${o.code}`}><Pencil className="size-4" /></Button>
              <Button size="icon" variant="ghost" className="size-8" onClick={() => setDeleting(o)} aria-label={`Delete ${o.code}`}><Trash2 className="size-4" /></Button>
            </div>
            <div className="numeric mt-3 flex flex-wrap gap-2 text-xs text-muted">
              <span>{o.lessonIds.length} lesson(s)</span>·<span>{o.questionCount} question(s)</span>
              {o.prerequisiteIds.length > 0 && <>· requires {o.prerequisiteIds.map((id) => <Badge key={id}>{byId.get(id)?.code ?? id}</Badge>)}</>}
            </div>
          </article>
        ))}
      </div>
      {editing && <ObjectiveDialog content={content} objective={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
      <ConfirmDialog open={!!deleting} onOpenChange={() => setDeleting(null)} title={`Delete objective ${deleting?.code}?`}
        description="Questions and lessons keep existing but lose this tag; students' mastery for it is deleted."
        loading={remove.isPending} onConfirm={() => deleting && remove.mutate(deleting.id)} />
    </div>
  )
}

function ObjectiveDialog({ content, objective, onClose }: { content: CourseContent; objective?: Objective; onClose: () => void }) {
  const [f, setF] = useState({
    code: objective?.code ?? '', title: objective?.title ?? '', description: objective?.description ?? '',
    prerequisiteIds: objective?.prerequisiteIds ?? [],
  })
  const save = useApiMutation((body: typeof f) =>
    objective ? api.put(`/teacher/objectives/${objective.id}`, body) : api.post(`/teacher/courses/${content.courseId}/objectives`, body),
  { invalidate: [['content', content.courseId], ['course', content.courseId]], success: 'Objective saved', onSuccess: onClose })
  const errors = fieldErrors(save.error)
  const candidates = content.objectives.filter((o) => o.id !== objective?.id)
  return (
    <Dialog open onOpenChange={onClose} title={objective ? `Edit ${objective.code}` : 'New learning objective'}>
      <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); save.mutate({ ...f, code: f.code.trim(), title: f.title.trim() }) }}>
        <div className="grid grid-cols-[8rem_1fr] gap-3">
          <Field label="Code" error={errors.code}>{(p) => <Input {...p} className="font-mono" maxLength={20} placeholder="OOP-1" value={f.code} onChange={(e) => setF({ ...f, code: e.target.value })} />}</Field>
          <Field label="Title" error={errors.title}>{(p) => <Input {...p} maxLength={255} value={f.title} onChange={(e) => setF({ ...f, title: e.target.value })} />}</Field>
        </div>
        <Field label="Description" error={errors.description}>{(p) => <Textarea {...p} className="min-h-20" maxLength={1000} value={f.description} onChange={(e) => setF({ ...f, description: e.target.value })} />}</Field>
        {candidates.length > 0 && (
          <fieldset>
            <legend className="mb-2 text-sm font-semibold">Prerequisite objectives</legend>
            <p className="mb-2 text-xs text-muted">Cycles are rejected by the server.</p>
            <div className="grid gap-2">
              {candidates.map((o) => (
                <Checkbox key={o.id} checked={f.prerequisiteIds.includes(o.id)} label={<><span className="numeric text-xs text-muted">{o.code}</span> {o.title}</>}
                  onChange={() => setF({ ...f, prerequisiteIds: f.prerequisiteIds.includes(o.id) ? f.prerequisiteIds.filter((x) => x !== o.id) : [...f.prerequisiteIds, o.id] })} />
              ))}
            </div>
            {errors.prerequisiteIds && <p className="mt-1 text-xs text-rose">{errors.prerequisiteIds}</p>}
          </fieldset>
        )}
        <div className="flex justify-end gap-2"><Button type="button" variant="outline" onClick={onClose}>Cancel</Button><Button type="submit" loading={save.isPending}>Save</Button></div>
      </form>
    </Dialog>
  )
}
