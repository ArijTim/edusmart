import { BookOpen, Clock, Users } from 'lucide-react'
import { Link } from 'react-router'
import { Badge } from '@/components/ui/badge'
import { cn, humanize } from '@/lib/utils'
import type { CourseCard } from '@/types/api'

const COVERS = ['from-navy-950 to-navy-800', 'from-[#0f3d3e] to-[#10B981]', 'from-[#1e3a8a] to-[#3B82F6]', 'from-[#78350f] to-[#F59E0B]']

/** Thumbnail if any, otherwise a generated typographic cover (initials on a ledger grid). */
export function CourseCover({ course, className }: { course: Pick<CourseCard, 'id' | 'title' | 'thumbnailUrl'>; className?: string }) {
  if (course.thumbnailUrl) {
    return <img src={course.thumbnailUrl} alt="" className={cn('h-full w-full object-cover', className)} />
  }
  const initials = course.title.split(/\s+/).slice(0, 2).map((w) => w[0]).join('').toUpperCase()
  return (
    <div className={cn('ledger-grid relative flex h-full w-full items-end bg-gradient-to-br p-4', COVERS[course.id % COVERS.length], className)}>
      <span className="font-display text-5xl leading-none font-semibold text-white/90 italic">{initials}</span>
    </div>
  )
}

export function CourseCardView({ course, to }: { course: CourseCard; to: string }) {
  return (
    <Link to={to} className="group flex flex-col overflow-hidden rounded-2xl border border-line bg-surface transition-all hover:-translate-y-0.5 hover:shadow-lg hover:shadow-navy-950/5">
      <div className="aspect-[16/8] overflow-hidden"><CourseCover course={course} className="transition-transform duration-500 group-hover:scale-[1.03]" /></div>
      <div className="flex flex-1 flex-col p-5">
        <div className="mb-2 flex flex-wrap items-center gap-2">
          {course.category && <Badge tone="accent">{course.category.name}</Badge>}
          <Badge>{humanize(course.difficulty)}</Badge>
        </div>
        <h3 className="font-display text-lg leading-snug font-semibold group-hover:text-accent">{course.title}</h3>
        <p className="mt-1 line-clamp-2 flex-1 text-sm text-muted">{course.summary}</p>
        <p className="mt-3 text-xs text-muted">by <span className="font-medium text-ink">{course.teacherName}</span></p>
        <div className="numeric mt-3 flex gap-4 border-t border-line pt-3 text-xs text-muted">
          <span className="flex items-center gap-1"><BookOpen className="size-3.5" />{course.lessonCount} lessons</span>
          <span className="flex items-center gap-1"><Clock className="size-3.5" />{course.totalMinutes} min</span>
          <span className="flex items-center gap-1"><Users className="size-3.5" />{course.enrollmentCount}</span>
        </div>
      </div>
    </Link>
  )
}
