import { ArrowRight, BookOpen, Compass } from 'lucide-react'
import { Link } from 'react-router'
import { CourseCover } from '@/components/CourseCardView'
import { StatusBadge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { EmptyState, ErrorState, SkeletonList } from '@/components/ui/feedback'
import { ProgressBar } from '@/components/ui/mastery'
import { PageHeader } from '@/components/ui/page'
import { useEnrollments } from '@/hooks/queries'
import { timeAgo } from '@/lib/utils'

export default function MyLearningPage() {
  const enrollments = useEnrollments()
  const list = enrollments.data?.filter((e) => e.status !== 'DROPPED') ?? []
  return (
    <>
      <PageHeader eyebrow="My learning" title="Your courses" description="Pick up where you left off."
        actions={<Button variant="outline" asChild><Link to="/courses"><Compass /> Find more courses</Link></Button>} />
      {enrollments.isLoading && <SkeletonList rows={3} />}
      {enrollments.error && <ErrorState error={enrollments.error} onRetry={() => enrollments.refetch()} />}
      {enrollments.data && list.length === 0 && (
        <EmptyState icon={<BookOpen />} title="You are not enrolled in any course"
          action={<Button asChild><Link to="/courses">Browse the catalog</Link></Button>}>
          Enroll in a course to start learning and receive personalised recommendations.
        </EmptyState>
      )}
      <div className="stagger grid gap-5 md:grid-cols-2">
        {list.map((e) => (
          <article key={e.id} className="flex overflow-hidden rounded-2xl border border-line bg-surface">
            <div className="hidden w-36 shrink-0 sm:block"><CourseCover course={{ id: e.courseId, title: e.courseTitle, thumbnailUrl: e.thumbnailUrl }} /></div>
            <div className="flex flex-1 flex-col p-5">
              <div className="flex items-start justify-between gap-2">
                <h2 className="font-display text-lg leading-snug font-semibold">{e.courseTitle}</h2>
                <StatusBadge status={e.status} />
              </div>
              <p className="text-xs text-muted">{e.teacherName} · last activity {timeAgo(e.lastActivityAt ?? e.enrolledAt)}</p>
              <div className="mt-4"><ProgressBar value={Number(e.progressPercent)} tone={e.status === 'COMPLETED' ? 'emerald' : 'accent'} /></div>
              <p className="numeric mt-1 text-xs text-muted">{Math.round(Number(e.progressPercent))}% complete</p>
              <div className="mt-4 flex flex-wrap gap-2">
                {e.nextLesson ? (
                  <Button size="sm" asChild><Link to={`/learn/courses/${e.courseId}/lessons/${e.nextLesson.id}`}>Next: {e.nextLesson.title} <ArrowRight /></Link></Button>
                ) : null}
                <Button size="sm" variant="outline" asChild><Link to={`/learn/courses/${e.courseId}`}>Open course</Link></Button>
              </div>
            </div>
          </article>
        ))}
      </div>
    </>
  )
}
