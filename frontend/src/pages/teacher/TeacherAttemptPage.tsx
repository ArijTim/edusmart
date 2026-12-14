import { useQuery } from '@tanstack/react-query'
import { ArrowLeft } from 'lucide-react'
import { useNavigate, useParams } from 'react-router'
import { Button } from '@/components/ui/button'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { get } from '@/hooks/queries'
import type { AttemptResult } from '@/types/api'
import { AttemptResultView } from '../student/AttemptResultBody'

export default function TeacherAttemptPage() {
  const attemptId = Number(useParams().attemptId)
  const navigate = useNavigate()
  const r = useQuery({ queryKey: ['teacher-attempt', attemptId], queryFn: () => get<AttemptResult>(`/teacher/attempts/${attemptId}`) })
  if (r.isLoading) return <SkeletonList rows={4} />
  if (r.error || !r.data) return <ErrorState error={r.error} />
  return (
    <AttemptResultView r={{ ...r.data, answersRevealed: true }}
      actions={<Button variant="outline" onClick={() => navigate(-1)}><ArrowLeft /> Back</Button>} />
  )
}
