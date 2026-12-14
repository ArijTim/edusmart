import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { StatusBadge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { Select } from '@/components/ui/form'
import { ProgressBar } from '@/components/ui/mastery'
import { PageHeader } from '@/components/ui/page'
import { get } from '@/hooks/queries'
import { formatDate, timeAgo } from '@/lib/utils'
import type { CourseCard, EnrollmentAdmin, Page } from '@/types/api'

export default function AdminEnrollmentsPage() {
  const [courseId, setCourseId] = useState('')
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const courses = useQuery({ queryKey: ['admin-courses', 'all'], queryFn: () => get<Page<CourseCard>>('/admin/courses', { size: 100 }) })
  const params = { courseId: courseId || undefined, status: status || undefined, page, size: 20 }
  const list = useQuery({ queryKey: ['admin-enrollments', params], queryFn: () => get<Page<EnrollmentAdmin>>('/admin/enrollments', params), placeholderData: keepPreviousData })
  return (
    <>
      <PageHeader eyebrow="Administration" title="Enrollments"
        actions={<>
          <Select aria-label="Course" value={courseId} onChange={(e) => { setCourseId(e.target.value); setPage(0) }}>
            <option value="">All courses</option>{courses.data?.content.map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
          </Select>
          <Select aria-label="Status" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0) }}>
            <option value="">All statuses</option><option value="ACTIVE">Active</option><option value="COMPLETED">Completed</option><option value="DROPPED">Dropped</option>
          </Select>
        </>} />
      {list.isLoading && <SkeletonList rows={4} />}
      {list.error && <ErrorState error={list.error} />}
      {list.data && (
        <div className="overflow-x-auto rounded-2xl border border-line bg-surface">
          <table className="w-full text-sm">
            <thead><tr className="eyebrow border-b border-line text-left"><th className="px-5 py-3">Student</th><th>Course</th><th>Status</th><th className="w-44">Progress</th><th>Enrolled</th><th className="pr-5 text-right">Last activity</th></tr></thead>
            <tbody>
              {list.data.content.map((e) => (
                <tr key={e.id} className="border-b border-line last:border-0">
                  <td className="px-5 py-3"><p className="font-semibold">{e.studentName}</p><p className="text-xs text-muted">{e.studentEmail}</p></td>
                  <td>{e.courseTitle}</td>
                  <td><StatusBadge status={e.status} /></td>
                  <td><ProgressBar value={Number(e.progressPercent)} /></td>
                  <td className="numeric text-muted">{formatDate(e.enrolledAt)}</td>
                  <td className="numeric pr-5 text-right text-muted">{timeAgo(e.lastActivityAt)}</td>
                </tr>
              ))}
              {list.data.content.length === 0 && <tr><td colSpan={6} className="px-5 py-6 text-center text-muted">No enrollment matches.</td></tr>}
            </tbody>
          </table>
          <div className="flex items-center justify-between border-t border-line px-5 py-3 text-sm">
            <span className="numeric text-muted">{list.data.totalElements} enrollment(s)</span>
            <span className="flex gap-2">
              <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button>
              <Button size="sm" variant="outline" disabled={page + 1 >= list.data.totalPages} onClick={() => setPage(page + 1)}>Next</Button>
            </span>
          </div>
        </div>
      )}
    </>
  )
}
