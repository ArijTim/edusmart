import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { StatusBadge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { Select } from '@/components/ui/form'
import { PageHeader } from '@/components/ui/page'
import { get } from '@/hooks/queries'
import { timeAgo } from '@/lib/utils'
import type { CourseCard, Page } from '@/types/api'

export default function AdminCoursesPage() {
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const params = { status: status || undefined, page, size: 20 }
  const courses = useQuery({ queryKey: ['admin-courses', params], queryFn: () => get<Page<CourseCard>>('/admin/courses', params), placeholderData: keepPreviousData })
  return (
    <>
      <PageHeader eyebrow="Administration" title="All courses" description="Every course on the platform, whatever its status. Admins can open any course editor."
        actions={<Select aria-label="Status" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0) }}>
          <option value="">All statuses</option><option value="PUBLISHED">Published</option><option value="DRAFT">Draft</option><option value="ARCHIVED">Archived</option>
        </Select>} />
      {courses.isLoading && <SkeletonList rows={4} />}
      {courses.error && <ErrorState error={courses.error} />}
      {courses.data && (
        <div className="overflow-x-auto rounded-2xl border border-line bg-surface">
          <table className="w-full text-sm">
            <thead><tr className="eyebrow border-b border-line text-left"><th className="px-5 py-3">Course</th><th>Teacher</th><th>Status</th><th className="text-right">Lessons</th><th className="text-right">Students</th><th className="text-right">Updated</th><th className="pr-5" /></tr></thead>
            <tbody>
              {courses.data.content.map((c) => (
                <tr key={c.id} className="border-b border-line last:border-0">
                  <td className="px-5 py-3 font-semibold">{c.title}<span className="block text-xs font-normal text-muted">{c.category?.name ?? 'Uncategorised'}</span></td>
                  <td>{c.teacherName}</td>
                  <td><StatusBadge status={c.status} /></td>
                  <td className="numeric text-right">{c.lessonCount}</td>
                  <td className="numeric text-right">{c.enrollmentCount}</td>
                  <td className="numeric text-right text-muted">{timeAgo(c.updatedAt)}</td>
                  <td className="pr-5 text-right"><Button size="sm" variant="ghost" asChild><Link to={`/teacher/courses/${c.id}`}>Open</Link></Button></td>
                </tr>
              ))}
            </tbody>
          </table>
          <div className="flex justify-end gap-2 border-t border-line px-5 py-3">
            <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button>
            <Button size="sm" variant="outline" disabled={page + 1 >= courses.data.totalPages} onClick={() => setPage(page + 1)}>Next</Button>
          </div>
        </div>
      )}
    </>
  )
}
