import { useQuery } from '@tanstack/react-query'
import { Users } from 'lucide-react'
import { StatusBadge } from '@/components/ui/badge'
import { EmptyState, ErrorState, SkeletonList } from '@/components/ui/feedback'
import { ProgressBar } from '@/components/ui/mastery'
import { get } from '@/hooks/queries'
import { formatDate, timeAgo } from '@/lib/utils'
import type { EnrollmentAdmin } from '@/types/api'

export function StudentsTab({ courseId }: { courseId: number }) {
  const students = useQuery({ queryKey: ['course-students', courseId], queryFn: () => get<EnrollmentAdmin[]>(`/teacher/courses/${courseId}/students`) })
  if (students.isLoading) return <SkeletonList rows={3} />
  if (students.error) return <ErrorState error={students.error} />
  if (!students.data?.length) return <EmptyState icon={<Users />} title="No student enrolled yet">Students appear here once they enroll in the published course.</EmptyState>
  return (
    <div className="overflow-x-auto rounded-2xl border border-line bg-surface">
      <table className="w-full text-sm">
        <thead><tr className="eyebrow border-b border-line text-left"><th className="px-5 py-3">Student</th><th>Status</th><th className="w-48">Progress</th><th>Enrolled</th><th className="pr-5 text-right">Last activity</th></tr></thead>
        <tbody>
          {students.data.map((e) => (
            <tr key={e.id} className="border-b border-line last:border-0">
              <td className="px-5 py-3"><p className="font-semibold">{e.studentName}</p><p className="text-xs text-muted">{e.studentEmail}</p></td>
              <td><StatusBadge status={e.status} /></td>
              <td><div className="flex items-center gap-2"><ProgressBar value={Number(e.progressPercent)} className="flex-1" /><span className="numeric w-10 text-xs">{Math.round(Number(e.progressPercent))}%</span></div></td>
              <td className="numeric text-muted">{formatDate(e.enrolledAt)}</td>
              <td className="numeric pr-5 text-right text-muted">{timeAgo(e.lastActivityAt)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
