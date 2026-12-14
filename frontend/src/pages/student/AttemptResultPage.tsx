import { useQuery } from '@tanstack/react-query'
import { ArrowRight, Lock, RotateCcw } from 'lucide-react'
import { Link, useParams } from 'react-router'
import { AttemptResultView } from './AttemptResultBody'
import { Button } from '@/components/ui/button'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { get } from '@/hooks/queries'
import type { AttemptResult, LearningPath } from '@/types/api'
import { RecommendationRow } from './StudentDashboardPage'

export default function AttemptResultPage() {
  const attemptId = Number(useParams().attemptId)
  const result = useQuery({ queryKey: ['attempt', attemptId], queryFn: () => get<AttemptResult>(`/attempts/${attemptId}`) })
  const courseId = result.data?.courseId
  const path = useQuery({
    queryKey: ['learning-path', courseId],
    queryFn: () => get<LearningPath>(`/me/courses/${courseId}/learning-path`),
    enabled: !!courseId,
  })
  if (result.isLoading) return <SkeletonList rows={4} />
  if (result.error || !result.data) return <ErrorState error={result.error} onRetry={() => result.refetch()} />
  const r = result.data

  return (
    <AttemptResultView r={r}
      actions={<>
        {r.attemptsLeft > 0 && !r.passed && <Button variant="outline" asChild><Link to={`/quizzes/${r.quizId}`}><RotateCcw /> Try again ({r.attemptsLeft} left)</Link></Button>}
        <Button asChild><Link to={`/learn/courses/${r.courseId}`}>Back to course <ArrowRight /></Link></Button>
      </>}
      side={
        <Card>
          <CardHeader eyebrow="Updated after this attempt" title="Your next steps" />
          <CardBody>
            <ol className="space-y-3">{path.data?.items.slice(0, 3).map((rec, i) => <RecommendationRow key={rec.id} rec={rec} index={i + 1} />)}</ol>
            {path.data?.items.length === 0 && <p className="text-sm text-muted">No recommendation pending.</p>}
          </CardBody>
        </Card>
      }
      hiddenNotice={!r.answersRevealed && (
        <p className="flex items-center gap-2 rounded-xl bg-surface-2 p-4 text-sm text-muted">
          <Lock className="size-4" /> The teacher keeps the correct answers hidden for this quiz.
        </p>
      )} />
  )
}
