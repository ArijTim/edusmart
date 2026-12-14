import { FileText, Link2, Pencil, PlayCircle, Plus, Trash2, Upload } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { ConfirmDialog, Dialog } from '@/components/ui/dialog'
import { EmptyState } from '@/components/ui/feedback'
import { Checkbox, Field, Input, Select, Textarea } from '@/components/ui/form'
import { useApiMutation } from '@/hooks/mutate'
import { api, fieldErrors } from '@/lib/api'
import type { CourseContent, EditorLesson, EditorModule, ResourceType } from '@/types/api'
import { MoveButtons, swap } from '../CourseEditorPage'

type Target = { kind: 'module'; module?: EditorModule } | { kind: 'lesson'; moduleId: number; lesson?: EditorLesson }

export function ContentTab({ content }: { content: CourseContent }) {
  const courseId = content.courseId
  const keys = [['content', courseId], ['course', courseId]]
  const [editing, setEditing] = useState<Target | null>(null)
  const [deleting, setDeleting] = useState<{ url: string; label: string } | null>(null)
  const [resourcesFor, setResourcesFor] = useState<EditorLesson | null>(null)

  const reorderModules = useApiMutation((ids: number[]) => api.put(`/teacher/courses/${courseId}/modules/order`, { orderedIds: ids }), { invalidate: keys })
  const reorderLessons = useApiMutation(({ moduleId, ids }: { moduleId: number; ids: number[] }) =>
    api.put(`/teacher/modules/${moduleId}/lessons/order`, { orderedIds: ids }), { invalidate: keys })
  const remove = useApiMutation((url: string) => api.delete(url), { invalidate: keys, success: 'Deleted', onSuccess: () => setDeleting(null) })

  const modules = content.modules
  // keep the resources dialog in sync with refetched content
  const liveResourcesLesson = resourcesFor && modules.flatMap((m) => m.lessons).find((l) => l.id === resourcesFor.id)

  return (
    <div className="space-y-4">
      {modules.length === 0 && (
        <EmptyState title="No module yet" action={<Button onClick={() => setEditing({ kind: 'module' })}><Plus /> Add the first module</Button>}>
          Structure your course in modules, then add lessons to each module.
        </EmptyState>
      )}
      {modules.map((m, mi) => (
        <section key={m.id} className="rounded-2xl border border-line bg-surface">
          <header className="flex flex-wrap items-center gap-3 border-b border-line px-5 py-3">
            <span className="numeric font-display text-2xl text-muted/60">{String(mi + 1).padStart(2, '0')}</span>
            <div className="min-w-0 flex-1">
              <h3 className="font-display text-lg font-semibold">{m.title}</h3>
              {m.description && <p className="text-sm text-muted">{m.description}</p>}
            </div>
            <MoveButtons first={mi === 0} last={mi === modules.length - 1}
              onUp={() => reorderModules.mutate(swap(modules, mi, mi - 1).map((x) => x.id))}
              onDown={() => reorderModules.mutate(swap(modules, mi, mi + 1).map((x) => x.id))} />
            <Button size="sm" variant="ghost" onClick={() => setEditing({ kind: 'module', module: m })}><Pencil /> Edit</Button>
            <Button size="sm" variant="ghost" onClick={() => setDeleting({ url: `/teacher/modules/${m.id}`, label: `module “${m.title}” and its lessons` })} aria-label="Delete module"><Trash2 /></Button>
          </header>
          <ul className="divide-y divide-line">
            {m.lessons.map((l, li) => (
              <li key={l.id} className="flex flex-wrap items-center gap-3 px-5 py-3">
                <div className="min-w-0 flex-1">
                  <p className="font-medium">{l.title}</p>
                  <div className="mt-1 flex flex-wrap items-center gap-1.5 text-xs text-muted">
                    <span className="numeric">{l.estimatedMinutes} min</span>
                    {l.videoUrl && <Badge><PlayCircle className="size-3" /> video</Badge>}
                    {l.objectives.map((o) => <Badge key={o.id} tone="accent">{o.code}</Badge>)}
                    {l.objectives.length === 0 && <span className="text-amber">no objective tagged</span>}
                  </div>
                </div>
                <Button size="sm" variant="outline" onClick={() => setResourcesFor(l)}><FileText /> Resources ({l.resources.length})</Button>
                <MoveButtons first={li === 0} last={li === m.lessons.length - 1}
                  onUp={() => reorderLessons.mutate({ moduleId: m.id, ids: swap(m.lessons, li, li - 1).map((x) => x.id) })}
                  onDown={() => reorderLessons.mutate({ moduleId: m.id, ids: swap(m.lessons, li, li + 1).map((x) => x.id) })} />
                <Button size="sm" variant="ghost" onClick={() => setEditing({ kind: 'lesson', moduleId: m.id, lesson: l })}><Pencil /> Edit</Button>
                <Button size="sm" variant="ghost" onClick={() => setDeleting({ url: `/teacher/lessons/${l.id}`, label: `lesson “${l.title}”` })} aria-label="Delete lesson"><Trash2 /></Button>
              </li>
            ))}
            <li className="px-5 py-3"><Button size="sm" variant="ghost" onClick={() => setEditing({ kind: 'lesson', moduleId: m.id })}><Plus /> Add lesson</Button></li>
          </ul>
        </section>
      ))}
      {modules.length > 0 && <Button variant="outline" onClick={() => setEditing({ kind: 'module' })}><Plus /> Add module</Button>}

      {editing?.kind === 'module' && <ModuleDialog courseId={courseId} module={editing.module} onClose={() => setEditing(null)} />}
      {editing?.kind === 'lesson' && <LessonDialog content={content} moduleId={editing.moduleId} lesson={editing.lesson} onClose={() => setEditing(null)} />}
      {liveResourcesLesson && <ResourcesDialog courseId={courseId} lesson={liveResourcesLesson} onClose={() => setResourcesFor(null)} />}
      <ConfirmDialog open={!!deleting} onOpenChange={() => setDeleting(null)} title="Delete permanently?"
        description={`This deletes the ${deleting?.label}. Student progress on deleted lessons is lost.`}
        loading={remove.isPending} onConfirm={() => deleting && remove.mutate(deleting.url)} />
    </div>
  )
}

function ModuleDialog({ courseId, module, onClose }: { courseId: number; module?: EditorModule; onClose: () => void }) {
  const [title, setTitle] = useState(module?.title ?? '')
  const [description, setDescription] = useState(module?.description ?? '')
  const save = useApiMutation((body: { title: string; description: string }) =>
    module ? api.put(`/teacher/modules/${module.id}`, body) : api.post(`/teacher/courses/${courseId}/modules`, body),
  { invalidate: [['content', courseId], ['course', courseId]], success: 'Module saved', onSuccess: onClose })
  const errors = fieldErrors(save.error)
  return (
    <Dialog open onOpenChange={onClose} title={module ? 'Edit module' : 'New module'}>
      <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); save.mutate({ title: title.trim(), description }) }}>
        <Field label="Title" error={errors.title}>{(p) => <Input {...p} required maxLength={200} value={title} onChange={(e) => setTitle(e.target.value)} />}</Field>
        <Field label="Description" error={errors.description}>{(p) => <Textarea {...p} maxLength={1000} className="min-h-20" value={description} onChange={(e) => setDescription(e.target.value)} />}</Field>
        <div className="flex justify-end gap-2"><Button type="button" variant="outline" onClick={onClose}>Cancel</Button><Button type="submit" loading={save.isPending} disabled={!title.trim()}>Save</Button></div>
      </form>
    </Dialog>
  )
}

function LessonDialog({ content, moduleId, lesson, onClose }: { content: CourseContent; moduleId: number; lesson?: EditorLesson; onClose: () => void }) {
  const [f, setF] = useState({
    title: lesson?.title ?? '', content: lesson?.content ?? '', videoUrl: lesson?.videoUrl ?? '',
    estimatedMinutes: lesson?.estimatedMinutes ?? 10, objectiveIds: lesson?.objectives.map((o) => o.id) ?? [],
  })
  const save = useApiMutation((body: typeof f) =>
    lesson ? api.put(`/teacher/lessons/${lesson.id}`, body) : api.post(`/teacher/modules/${moduleId}/lessons`, body),
  { invalidate: [['content', content.courseId], ['course', content.courseId]], success: 'Lesson saved', onSuccess: onClose })
  const errors = fieldErrors(save.error)
  const submit = (e: FormEvent) => { e.preventDefault(); save.mutate({ ...f, title: f.title.trim() }) }
  const toggle = (id: number) => setF({ ...f, objectiveIds: f.objectiveIds.includes(id) ? f.objectiveIds.filter((x) => x !== id) : [...f.objectiveIds, id] })

  return (
    <Dialog open onOpenChange={onClose} title={lesson ? 'Edit lesson' : 'New lesson'} wide>
      <form className="space-y-4" onSubmit={submit}>
        <div className="grid gap-4 sm:grid-cols-[1fr_8rem]">
          <Field label="Title" error={errors.title}>{(p) => <Input {...p} required maxLength={200} value={f.title} onChange={(e) => setF({ ...f, title: e.target.value })} />}</Field>
          <Field label="Minutes" error={errors.estimatedMinutes}>{(p) => <Input {...p} type="number" min={1} max={600} value={f.estimatedMinutes} onChange={(e) => setF({ ...f, estimatedMinutes: Number(e.target.value) })} />}</Field>
        </div>
        <Field label="Content (Markdown)" error={errors.content} hint="Headings, lists, code blocks and links are supported. Raw HTML is not rendered.">
          {(p) => <Textarea {...p} className="min-h-64 font-mono text-[0.85rem]" value={f.content} onChange={(e) => setF({ ...f, content: e.target.value })} />}
        </Field>
        <Field label="Video URL (optional)" error={errors.videoUrl}>{(p) => <Input {...p} type="url" placeholder="https://…" value={f.videoUrl} onChange={(e) => setF({ ...f, videoUrl: e.target.value })} />}</Field>
        <fieldset>
          <legend className="mb-2 text-sm font-semibold">Learning objectives covered</legend>
          {content.objectives.length === 0 ? <p className="text-sm text-muted">Create objectives in the “Learning objectives” tab first.</p> : (
            <div className="grid gap-2 sm:grid-cols-2">
              {content.objectives.map((o) => (
                <Checkbox key={o.id} checked={f.objectiveIds.includes(o.id)} onChange={() => toggle(o.id)}
                  label={<><span className="numeric text-xs text-muted">{o.code}</span> {o.title}</>} />
              ))}
            </div>
          )}
        </fieldset>
        <div className="flex justify-end gap-2"><Button type="button" variant="outline" onClick={onClose}>Cancel</Button><Button type="submit" loading={save.isPending} disabled={!f.title.trim()}>Save lesson</Button></div>
      </form>
    </Dialog>
  )
}

function ResourcesDialog({ courseId, lesson, onClose }: { courseId: number; lesson: EditorLesson; onClose: () => void }) {
  const keys = [['content', courseId]]
  const [link, setLink] = useState({ type: 'LINK' as ResourceType, title: '', url: '' })
  const [pdfTitle, setPdfTitle] = useState('')
  const addLink = useApiMutation((body: typeof link) => api.post(`/teacher/lessons/${lesson.id}/resources`, body),
    { invalidate: keys, success: 'Resource added', onSuccess: () => setLink({ type: 'LINK', title: '', url: '' }) })
  const upload = useApiMutation((file: File) => {
    const fd = new FormData()
    fd.append('title', pdfTitle.trim() || file.name.replace(/\.pdf$/i, ''))
    fd.append('file', file)
    return api.post(`/teacher/lessons/${lesson.id}/resources`, fd)
  }, { invalidate: keys, success: 'PDF uploaded', onSuccess: () => setPdfTitle('') })
  const remove = useApiMutation((id: number) => api.delete(`/teacher/resources/${id}`), { invalidate: keys, success: 'Resource removed' })
  const errors = fieldErrors(addLink.error)

  return (
    <Dialog open onOpenChange={onClose} title={`Resources · ${lesson.title}`} wide>
      <ul className="mb-6 divide-y divide-line rounded-xl border border-line">
        {lesson.resources.length === 0 && <li className="p-4 text-sm text-muted">No resource yet.</li>}
        {lesson.resources.map((r) => (
          <li key={r.id} className="flex items-center gap-3 px-4 py-2.5 text-sm">
            {r.type === 'PDF' ? <FileText className="size-4 text-rose" /> : r.type === 'VIDEO' ? <PlayCircle className="size-4 text-accent" /> : <Link2 className="size-4 text-accent" />}
            <span className="flex-1">{r.title}</span>
            {r.fileSize ? <span className="numeric text-xs text-muted">{Math.round(r.fileSize / 1024)} KB</span> : null}
            <Button size="icon" variant="ghost" className="size-8" onClick={() => remove.mutate(r.id)} aria-label={`Remove ${r.title}`}><Trash2 className="size-4" /></Button>
          </li>
        ))}
      </ul>
      <div className="grid gap-6 md:grid-cols-2">
        <form className="space-y-3" onSubmit={(e) => { e.preventDefault(); addLink.mutate(link) }}>
          <p className="eyebrow">Add a link or video</p>
          <Select aria-label="Resource type" value={link.type} onChange={(e) => setLink({ ...link, type: e.target.value as ResourceType })}>
            <option value="LINK">Link</option><option value="VIDEO">Video</option>
          </Select>
          <Field label="Title" error={errors.title}>{(p) => <Input {...p} value={link.title} onChange={(e) => setLink({ ...link, title: e.target.value })} />}</Field>
          <Field label="URL" error={errors.url}>{(p) => <Input {...p} type="url" placeholder="https://…" value={link.url} onChange={(e) => setLink({ ...link, url: e.target.value })} />}</Field>
          <Button type="submit" size="sm" loading={addLink.isPending}><Plus /> Add</Button>
        </form>
        <div className="space-y-3">
          <p className="eyebrow">Upload a PDF (max 10 MB)</p>
          <Field label="Title (optional)">{(p) => <Input {...p} value={pdfTitle} onChange={(e) => setPdfTitle(e.target.value)} />}</Field>
          <label className="flex cursor-pointer items-center justify-center gap-2 rounded-xl border-2 border-dashed border-line p-6 text-sm text-muted hover:border-accent">
            <Upload className="size-4" /> {upload.isPending ? 'Uploading…' : 'Choose a PDF file'}
            <input type="file" accept="application/pdf" className="sr-only"
              onChange={(e) => { const file = e.target.files?.[0]; if (file) upload.mutate(file); e.target.value = '' }} />
          </label>
        </div>
      </div>
    </Dialog>
  )
}
