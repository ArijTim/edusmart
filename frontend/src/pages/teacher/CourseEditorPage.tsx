import { useQuery } from '@tanstack/react-query'
import { Archive, ArrowDown, ArrowUp, Eye, FileUp, Rocket, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { StatusBadge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { ConfirmDialog } from '@/components/ui/dialog'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { PageHeader } from '@/components/ui/page'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { useApiMutation } from '@/hooks/mutate'
import { get, useCourseDetail } from '@/hooks/queries'
import { api, fieldErrors } from '@/lib/api'
import type { CourseContent, CourseRequest } from '@/types/api'
import { CourseForm } from './CourseForm'
import { ContentTab } from './editor/ContentTab'
import { ObjectivesTab } from './editor/ObjectivesTab'
import { QuizzesTab } from './editor/QuizzesTab'
import { StudentsTab } from './editor/StudentsTab'

export default function CourseEditorPage() {
  const courseId = Number(useParams().courseId)
  const navigate = useNavigate()
  const detail = useCourseDetail(courseId)
  const content = useQuery({ queryKey: ['content', courseId], queryFn: () => get<CourseContent>(`/teacher/courses/${courseId}/content`) })
  const [confirm, setConfirm] = useState<null | 'publish' | 'archive' | 'delete'>(null)
  const keys = [['course', courseId], ['content', courseId], ['teacher-courses']]

  const update = useApiMutation((r: CourseRequest) => api.put(`/teacher/courses/${courseId}`, r), { invalidate: keys, success: 'Course saved' })
  const lifecycle = useApiMutation((action: 'publish' | 'archive') => api.post(`/teacher/courses/${courseId}/${action}`),
    { invalidate: keys, success: (_d) => 'Course status updated', onSuccess: () => setConfirm(null) })
  const remove = useApiMutation(() => api.delete(`/teacher/courses/${courseId}`),
    { invalidate: [['teacher-courses']], success: 'Course deleted', onSuccess: () => navigate('/teacher/courses') })
  const thumbnail = useApiMutation((file: File) => {
    const fd = new FormData()
    fd.append('file', file)
    return api.post(`/teacher/courses/${courseId}/thumbnail`, fd)
  }, { invalidate: keys, success: 'Thumbnail updated' })

  if (detail.isLoading || content.isLoading) return <SkeletonList rows={5} />
  if (detail.error || !detail.data) return <ErrorState error={detail.error} onRetry={() => detail.refetch()} />
  if (content.error || !content.data) return <ErrorState error={content.error} onRetry={() => content.refetch()} />
  const d = detail.data
  const status = d.card.status

  return (
    <>
      <PageHeader eyebrow={<span className="flex items-center gap-2">Course editor <StatusBadge status={status} /></span>} title={d.card.title}
        actions={<>
          <Button variant="ghost" asChild><Link to={`/courses/${courseId}`}><Eye /> Preview</Link></Button>
          {status !== 'PUBLISHED' && <Button variant="success" onClick={() => setConfirm('publish')}><Rocket /> Publish</Button>}
          {status === 'PUBLISHED' && <Button variant="outline" onClick={() => setConfirm('archive')}><Archive /> Archive</Button>}
        </>} />

      <Tabs defaultValue="content">
        <TabsList>
          <TabsTrigger value="content">Modules & lessons</TabsTrigger>
          <TabsTrigger value="objectives">Learning objectives ({content.data.objectives.length})</TabsTrigger>
          <TabsTrigger value="quizzes">Quizzes</TabsTrigger>
          <TabsTrigger value="students">Students</TabsTrigger>
          <TabsTrigger value="details">Details</TabsTrigger>
        </TabsList>
        <TabsContent value="content"><ContentTab content={content.data} /></TabsContent>
        <TabsContent value="objectives"><ObjectivesTab content={content.data} /></TabsContent>
        <TabsContent value="quizzes"><QuizzesTab content={content.data} /></TabsContent>
        <TabsContent value="students"><StudentsTab courseId={courseId} /></TabsContent>
        <TabsContent value="details">
          <div className="grid gap-6 lg:grid-cols-[1.6fr_1fr]">
            <Card>
              <CardHeader eyebrow="Catalog card" title="Course details" />
              <CardBody>
                <CourseForm submitLabel="Save changes" pending={update.isPending} errors={fieldErrors(update.error)}
                  initial={{ title: d.card.title, summary: d.card.summary, description: d.description, categoryId: d.card.category?.id,
                    difficulty: d.card.difficulty, language: d.language, prerequisiteIds: d.prerequisites.map((p) => p.id) }}
                  onSubmit={(r) => update.mutate(r)} />
              </CardBody>
            </Card>
            <div className="space-y-6">
              <Card>
                <CardHeader eyebrow="Thumbnail" title="Cover image" />
                <CardBody className="space-y-3">
                  {d.card.thumbnailUrl && <img src={d.card.thumbnailUrl} alt="" className="aspect-video w-full rounded-xl object-cover" />}
                  <label className="flex cursor-pointer items-center justify-center gap-2 rounded-xl border-2 border-dashed border-line p-5 text-sm text-muted hover:border-accent">
                    <FileUp className="size-4" /> {thumbnail.isPending ? 'Uploading…' : 'Upload PNG, JPEG or WebP (max 2 MB)'}
                    <input type="file" accept="image/png,image/jpeg,image/webp" className="sr-only"
                      onChange={(e) => { const f = e.target.files?.[0]; if (f) thumbnail.mutate(f); e.target.value = '' }} />
                  </label>
                </CardBody>
              </Card>
              <Card>
                <CardHeader eyebrow="Danger zone" title="Delete course" />
                <CardBody>
                  <p className="mb-3 text-sm text-muted">Only possible while no student is enrolled. Archive the course otherwise.</p>
                  <Button variant="danger" onClick={() => setConfirm('delete')}><Trash2 /> Delete course</Button>
                </CardBody>
              </Card>
            </div>
          </div>
        </TabsContent>
      </Tabs>

      <ConfirmDialog open={confirm === 'publish'} onOpenChange={() => setConfirm(null)} title="Publish this course?" danger={false}
        description="It becomes visible in the catalog and students can enroll. A course needs at least one lesson." confirmLabel="Publish"
        loading={lifecycle.isPending} onConfirm={() => lifecycle.mutate('publish')} />
      <ConfirmDialog open={confirm === 'archive'} onOpenChange={() => setConfirm(null)} title="Archive this course?" danger={false}
        description="It disappears from the catalog. Enrolled students keep access to their results." confirmLabel="Archive"
        loading={lifecycle.isPending} onConfirm={() => lifecycle.mutate('archive')} />
      <ConfirmDialog open={confirm === 'delete'} onOpenChange={() => setConfirm(null)} title="Delete this course permanently?"
        description="Modules, lessons, objectives and quizzes are deleted. This cannot be undone." confirmLabel="Delete"
        loading={remove.isPending} onConfirm={() => remove.mutate(undefined)} />
    </>
  )
}

export function MoveButtons({ onUp, onDown, first, last }: { onUp: () => void; onDown: () => void; first: boolean; last: boolean }) {
  return (
    <span className="flex">
      <Button size="icon" variant="ghost" className="size-7" disabled={first} onClick={onUp} aria-label="Move up"><ArrowUp className="size-3.5" /></Button>
      <Button size="icon" variant="ghost" className="size-7" disabled={last} onClick={onDown} aria-label="Move down"><ArrowDown className="size-3.5" /></Button>
    </span>
  )
}

export const swap = <T,>(arr: T[], i: number, j: number) => { const c = [...arr]; [c[i], c[j]] = [c[j], c[i]]; return c }
