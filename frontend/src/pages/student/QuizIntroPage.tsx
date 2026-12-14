import { ArrowRight, Clock, ListChecks, RotateCcw, Target } from 'lucide-react'
import { Link, useParams } from 'react-router'
import { useQuery } from '@tanstack/react-query'
import { Badge, StatusBadge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { PageHeader } from '@/components/ui/page'
import { get } from '@/hooks/queries'
import { formatDate, humanize, pct } from '@/lib/utils'
import type { StudentQuiz } from '@/types/api'

export default function QuizIntroPage() {
  const quizId = Number(useParams().quizId)
  const quiz = useQuery({ queryKey: ['student-quiz', quizId], queryFn: () => get<StudentQuiz>(`/quizzes/${quizId}`) })
  if (quiz.isLoading) return <SkeletonList rows={3} />
  if (quiz.error || !quiz.data) return <ErrorState error={quiz.error} onRetry={() => quiz.refetch()} />
  const q = quiz.data
  const left = q.maxAttempts - q.attemptsUsed
  const canStart = !!q.inProgressAttemptId || left > 0

  return (
    <>
      <PageHeader eyebrow={q.courseTitle} title={q.title} description={q.description}
        actions={<Button variant="outline" asChild><Link to={`/learn/courses/${q.courseId}`}>Back to course</Link></Button>} />
      <div className="stagger grid gap-6 lg:grid-cols-[1fr_1.2fr]">
        <Card>
          <CardHeader eyebrow="Rules" title="Before you start" />
          <CardBody className="space-y-4 text-sm">
            <p className="flex items-center gap-3"><ListChecks className="size-5 text-accent" />{q.questionCount} questions · {humanize(q.difficulty)} · {humanize(q.kind)}</p>
            <p className="flex items-center gap-3"><Clock className="size-5 text-accent" />{q.durationMinutes ? `${q.durationMinutes} minutes — submitted automatically when time is up` : 'No time limit'}</p>
            <p className="flex items-center gap-3"><Target className="size-5 text-accent" />Passing score: {q.passingScore}%</p>
            <p className="flex items-center gap-3"><RotateCcw className="size-5 text-accent" />{q.attemptsUsed} of {q.maxAttempts} attempt(s) used</p>
            {q.inProgressAttemptId ? (
              <Button size="lg" className="w-full" asChild><Link to={`/quizzes/${quizId}/play`}>Resume attempt <ArrowRight /></Link></Button>
            ) : canStart ? (
              <Button size="lg" className="w-full" asChild><Link to={`/quizzes/${quizId}/play`}>Start attempt {q.attemptsUsed + 1} <ArrowRight /></Link></Button>
            ) : (
              <p className="rounded-xl bg-surface-2 p-4 text-muted">You have used all attempts for this quiz.</p>
            )}
          </CardBody>
        </Card>
        <Card>
          <CardHeader eyebrow="History" title="Your attempts"
            action={q.bestScore != null && <Badge tone={q.passed ? 'emerald' : 'amber'}>best {pct(q.bestScore, 1)}</Badge>} />
          <CardBody>
            {q.attempts.length === 0 ? <p className="text-sm text-muted">No attempt yet.</p> : (
              <ul className="divide-y divide-line">
                {q.attempts.map((a) => (
                  <li key={a.id} className="flex items-center gap-3 py-3 text-sm">
                    <span className="numeric w-8 text-muted">#{a.attemptNumber}</span>
                    <StatusBadge status={a.status} />
                    <span className="numeric flex-1 text-muted">{formatDate(a.submittedAt ?? a.startedAt, true)}</span>
                    {a.scorePercent != null && <span className="numeric font-semibold">{pct(a.scorePercent, 1)}</span>}
                    {a.status !== 'IN_PROGRESS' && <Button size="sm" variant="ghost" asChild><Link to={`/attempts/${a.id}`}>Details</Link></Button>}
                  </li>
                ))}
              </ul>
            )}
          </CardBody>
        </Card>
      </div>
    </>
  )
}
