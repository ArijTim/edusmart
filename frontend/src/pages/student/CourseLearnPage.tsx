import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowRight, CheckCircle2, Circle, ClipboardList, LogOut, Route } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { toast } from 'sonner'
import { Badge, StatusBadge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { ConfirmDialog } from '@/components/ui/dialog'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { ProgressRing } from '@/components/ui/mastery'
import { PageHeader } from '@/components/ui/page'
import { get, useCourseDetail, useLearningPath, useStudentQuizzes } from '@/hooks/queries'
import { api, errorMessage } from '@/lib/api'
import { cn, humanize, pct } from '@/lib/utils'
import type { CourseProgress } from '@/types/api'
import { RecommendationRow } from './StudentDashboardPage'

export default function CourseLearnPage() {
  const courseId = Number(useParams().courseId)
  const course = useCourseDetail(courseId)
  const progress = useQuery({ queryKey: ['progress', courseId], queryFn: () => get<CourseProgress>(`/me/courses/${courseId}/progress`) })
  const quizzes = useStudentQuizzes(courseId)
  const path = useLearningPath(courseId)
  const [confirmDrop, setConfirmDrop] = useState(false)
  const qc = useQueryClient()
  const navigate = useNavigate()
  const drop = useMutation({
    mutationFn: () => api.delete(`/courses/${courseId}/enroll`),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['enrollments'] }); toast.success('You left the course.'); navigate('/learn') },
    onError: (e) => toast.error(errorMessage(e)),
  })

  if (course.isLoading) return <SkeletonList rows={4} />
  if (course.error || !course.data) return <ErrorState error={course.error} onRetry={() => course.refetch()} />
  const done = new Set(progress.data?.completedLessonIds ?? [])
  const lessons = course.data.modules.flatMap((m) => m.lessons)
  const next = lessons.find((l) => !done.has(l.id))

  return (
    <>
      <PageHeader eyebrow="Course" title={course.data.card.title}
        description={course.data.card.summary}
        actions={<>
          {next && <Button asChild><Link to={`/learn/courses/${courseId}/lessons/${next.id}`}>{done.size ? 'Continue' : 'Start'}: {next.title} <ArrowRight /></Link></Button>}
          <Button variant="ghost" onClick={() => setConfirmDrop(true)}><LogOut /> Leave course</Button>
        </>} />
      <div className="stagger grid gap-6 lg:grid-cols-[1.5fr_1fr]">
        <Card>
          <CardHeader eyebrow="Syllabus" title="Lessons"
            action={progress.data && <ProgressRing value={Number(progress.data.progressPercent)} size={56} />} />
          <CardBody>
            {course.data.modules.map((m, i) => (
              <section key={m.id} className="mb-6 last:mb-0">
                <p className="eyebrow mb-2">Module {i + 1} · {m.title}</p>
                <ul className="divide-y divide-line rounded-xl border border-line">
                  {m.lessons.map((l) => {
                    const completed = done.has(l.id)
                    return (
                      <li key={l.id}>
                        <Link to={`/learn/courses/${courseId}/lessons/${l.id}`} className="flex items-center gap-3 px-4 py-3 hover:bg-surface-2">
                          {completed ? <CheckCircle2 className="size-5 text-emerald" aria-label="Completed" /> : <Circle className="size-5 text-line" aria-label="Not completed" />}
                          <span className={cn('flex-1 text-sm', completed && 'text-muted')}>{l.title}</span>
                          <span className="numeric text-xs text-muted">{l.estimatedMinutes} min</span>
                        </Link>
                      </li>
                    )
                  })}
                </ul>
              </section>
            ))}
          </CardBody>
        </Card>
        <div className="space-y-6">
          <Card>
            <CardHeader eyebrow="Adaptive path" title="What to do next"
              action={<Button variant="link" size="sm" asChild><Link to="/learn/path"><Route /> Details</Link></Button>} />
            <CardBody>
              {path.isLoading && <SkeletonList rows={2} />}
              {path.data && path.data.items.length === 0 && <p className="text-sm text-muted">Complete a lesson or a quiz to receive recommendations.</p>}
              <ol className="space-y-3">{path.data?.items.slice(0, 3).map((r, i) => <RecommendationRow key={r.id} rec={r} index={i + 1} />)}</ol>
            </CardBody>
          </Card>
          <Card>
            <CardHeader eyebrow="Assessments" title="Quizzes" />
            <CardBody>
              {quizzes.data?.length === 0 && <p className="text-sm text-muted">No quiz is published for this course yet.</p>}
              <ul className="space-y-3">
                {quizzes.data?.map((q) => (
                  <li key={q.id}>
                    <Link to={`/quizzes/${q.id}`} className="flex items-center gap-3 rounded-xl border border-line p-3 hover:border-accent">
                      <ClipboardList className="size-5 text-accent" />
                      <span className="min-w-0 flex-1">
                        <span className="block truncate font-semibold">{q.title}</span>
                        <span className="numeric text-xs text-muted">{q.questionCount} questions · {q.attemptsUsed}/{q.maxAttempts} attempts · {humanize(q.difficulty)}</span>
                      </span>
                      {q.bestScore != null ? <Badge tone={q.passed ? 'emerald' : 'amber'}>{pct(q.bestScore)}</Badge> : <StatusBadge status={q.kind} />}
                    </Link>
                  </li>
                ))}
              </ul>
            </CardBody>
          </Card>
        </div>
      </div>
      <ConfirmDialog open={confirmDrop} onOpenChange={setConfirmDrop} title="Leave this course?" confirmLabel="Leave course"
        description="Your progress and results are kept: you can enroll again later." loading={drop.isPending} onConfirm={() => drop.mutate()} />
    </>
  )
}
