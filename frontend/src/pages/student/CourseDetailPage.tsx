import { ArrowRight, BookOpen, CheckCircle2, Clock, Pencil, Target, Users } from 'lucide-react'
import { Link, useNavigate, useParams } from 'react-router'
import Markdown from 'react-markdown'
import { useAuth } from '@/auth/AuthContext'
import { CourseCover } from '@/components/CourseCardView'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { ProgressBar } from '@/components/ui/mastery'
import { useCourseDetail, useEnroll } from '@/hooks/queries'
import { humanize } from '@/lib/utils'

export default function CourseDetailPage() {
  const courseId = Number(useParams().courseId)
  const { user } = useAuth()
  const navigate = useNavigate()
  const course = useCourseDetail(courseId)
  const enroll = useEnroll()

  if (course.isLoading) return <SkeletonList rows={4} />
  if (course.error || !course.data) return <ErrorState error={course.error} onRetry={() => course.refetch()} />
  const { card, viewerEnrollment, modules, objectives, prerequisites } = course.data
  const enrolled = viewerEnrollment && viewerEnrollment.status !== 'DROPPED'

  return (
    <div className="stagger space-y-8">
      <section className="grid overflow-hidden rounded-3xl border border-line bg-surface lg:grid-cols-[1.3fr_1fr]">
        <div className="p-8 md:p-10">
          <div className="mb-4 flex flex-wrap gap-2">
            {card.category && <Badge tone="accent">{card.category.name}</Badge>}
            <Badge>{humanize(card.difficulty)}</Badge>
            {card.status !== 'PUBLISHED' && <Badge tone="amber">{card.status.toLowerCase()}</Badge>}
          </div>
          <h1 className="text-4xl leading-tight font-semibold">{card.title}</h1>
          <p className="mt-3 text-lg text-muted">{card.summary}</p>
          <p className="mt-4 text-sm">Taught by <span className="font-semibold">{card.teacherName}</span></p>
          <div className="numeric mt-6 flex flex-wrap gap-6 text-sm text-muted">
            <span className="flex items-center gap-1.5"><BookOpen className="size-4" />{card.lessonCount} lessons · {card.moduleCount} modules</span>
            <span className="flex items-center gap-1.5"><Clock className="size-4" />{card.totalMinutes} min</span>
            <span className="flex items-center gap-1.5"><Users className="size-4" />{card.enrollmentCount} learners</span>
          </div>
          <div className="mt-8 flex flex-wrap items-center gap-3">
            {user?.role === 'STUDENT' && !enrolled && (
              <Button size="lg" loading={enroll.isPending}
                onClick={() => enroll.mutate(courseId, { onSuccess: () => navigate(`/learn/courses/${courseId}`) })}>
                Enroll for free <ArrowRight />
              </Button>
            )}
            {user?.role === 'STUDENT' && enrolled && (
              <>
                <Button size="lg" asChild><Link to={`/learn/courses/${courseId}`}>Continue learning <ArrowRight /></Link></Button>
                <div className="w-48"><ProgressBar value={viewerEnrollment.progressPercent} /><p className="numeric mt-1 text-xs text-muted">{Math.round(viewerEnrollment.progressPercent)}% complete</p></div>
              </>
            )}
            {course.data.viewerIsOwner && (
              <Button size="lg" variant="outline" asChild><Link to={`/teacher/courses/${courseId}`}><Pencil /> Edit course</Link></Button>
            )}
          </div>
        </div>
        <div className="min-h-56"><CourseCover course={card} /></div>
      </section>

      <div className="grid gap-6 lg:grid-cols-[1.4fr_1fr]">
        <div className="space-y-6">
          {course.data.description && (
            <Card><CardHeader eyebrow="About" title="Course description" />
              <CardBody className="prose-lesson"><Markdown>{course.data.description}</Markdown></CardBody></Card>
          )}
          <Card>
            <CardHeader eyebrow="Syllabus" title="Modules and lessons" />
            <CardBody>
              <ol className="space-y-5">
                {modules.map((m, i) => (
                  <li key={m.id}>
                    <p className="font-semibold"><span className="numeric mr-2 text-muted">{String(i + 1).padStart(2, '0')}</span>{m.title}</p>
                    {m.description && <p className="ml-8 text-sm text-muted">{m.description}</p>}
                    <ul className="mt-2 ml-8 space-y-1 border-l border-line pl-4">
                      {m.lessons.map((l) => (
                        <li key={l.id} className="flex justify-between gap-3 text-sm">
                          <span>{l.title}</span><span className="numeric text-xs text-muted">{l.estimatedMinutes} min</span>
                        </li>
                      ))}
                    </ul>
                  </li>
                ))}
              </ol>
            </CardBody>
          </Card>
        </div>
        <div className="space-y-6">
          <Card>
            <CardHeader eyebrow="Outcomes" title="What you will master" />
            <CardBody>
              {objectives.length === 0 ? <p className="text-sm text-muted">No learning objective defined yet.</p> : (
                <ul className="space-y-3">
                  {objectives.map((o) => (
                    <li key={o.id} className="flex gap-3 text-sm">
                      <Target className="mt-0.5 size-4 shrink-0 text-emerald" />
                      <span><span className="numeric mr-1.5 text-xs text-muted">{o.code}</span>{o.title}</span>
                    </li>
                  ))}
                </ul>
              )}
            </CardBody>
          </Card>
          {prerequisites.length > 0 && (
            <Card>
              <CardHeader eyebrow="Before you start" title="Recommended prerequisites" />
              <CardBody>
                <ul className="space-y-2">
                  {prerequisites.map((p) => (
                    <li key={p.id}><Link to={`/courses/${p.id}`} className="flex items-center gap-2 text-sm font-medium text-accent hover:underline"><CheckCircle2 className="size-4" />{p.title}</Link></li>
                  ))}
                </ul>
              </CardBody>
            </Card>
          )}
        </div>
      </div>
    </div>
  )
}
