import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Library, Plus } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { toast } from 'sonner'
import { CourseCover } from '@/components/CourseCardView'
import { StatusBadge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { EmptyState, ErrorState, SkeletonList } from '@/components/ui/feedback'
import { PageHeader } from '@/components/ui/page'
import { get } from '@/hooks/queries'
import { api, errorMessage, fieldErrors } from '@/lib/api'
import { timeAgo } from '@/lib/utils'
import type { CourseCard, CourseDetail, CourseRequest, Page } from '@/types/api'
import { CourseForm } from './CourseForm'

export default function TeacherCoursesPage() {
  const [open, setOpen] = useState(false)
  const navigate = useNavigate()
  const qc = useQueryClient()
  const courses = useQuery({ queryKey: ['teacher-courses'], queryFn: () => get<Page<CourseCard>>('/teacher/courses', { size: 100 }) })
  const create = useMutation({
    mutationFn: (r: CourseRequest) => api.post<CourseDetail>('/teacher/courses', r).then((x) => x.data),
    onSuccess: (c) => {
      qc.invalidateQueries({ queryKey: ['teacher-courses'] })
      toast.success('Draft course created')
      navigate(`/teacher/courses/${c.card.id}`)
    },
    onError: (e) => toast.error(errorMessage(e)),
  })

  return (
    <>
      <PageHeader eyebrow="Authoring" title="My courses" description="Courses stay in draft until you publish them."
        actions={<Button onClick={() => setOpen(true)}><Plus /> New course</Button>} />
      {courses.isLoading && <SkeletonList rows={3} />}
      {courses.error && <ErrorState error={courses.error} onRetry={() => courses.refetch()} />}
      {courses.data?.content.length === 0 && (
        <EmptyState icon={<Library />} title="No course yet" action={<Button onClick={() => setOpen(true)}><Plus /> Create your first course</Button>}>
          Create a course, add modules, lessons and learning objectives, then build quizzes.
        </EmptyState>
      )}
      <div className="stagger grid gap-4">
        {courses.data?.content.map((c) => (
          <Link key={c.id} to={`/teacher/courses/${c.id}`} className="group flex overflow-hidden rounded-2xl border border-line bg-surface hover:border-accent">
            <div className="hidden w-40 shrink-0 sm:block"><CourseCover course={c} /></div>
            <div className="flex flex-1 flex-wrap items-center gap-6 p-5">
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-2"><h2 className="font-display text-lg font-semibold group-hover:text-accent">{c.title}</h2><StatusBadge status={c.status} /></div>
                <p className="line-clamp-1 text-sm text-muted">{c.summary}</p>
              </div>
              <dl className="numeric grid grid-cols-3 gap-6 text-center text-sm">
                <div><dt className="eyebrow">Modules</dt><dd className="font-semibold">{c.moduleCount}</dd></div>
                <div><dt className="eyebrow">Lessons</dt><dd className="font-semibold">{c.lessonCount}</dd></div>
                <div><dt className="eyebrow">Students</dt><dd className="font-semibold">{c.enrollmentCount}</dd></div>
              </dl>
              <p className="text-xs text-muted">updated {timeAgo(c.updatedAt)}</p>
            </div>
          </Link>
        ))}
      </div>
      <Dialog open={open} onOpenChange={setOpen} title="New course" description="It is created as a draft, visible only to you." wide>
        <CourseForm submitLabel="Create draft" pending={create.isPending} errors={fieldErrors(create.error)} onSubmit={(r) => create.mutate(r)} />
      </Dialog>
    </>
  )
}
