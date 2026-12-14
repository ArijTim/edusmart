import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate, useParams } from 'react-router'
import { toast } from 'sonner'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { api, errorMessage } from '@/lib/api'
import type { AnswerSubmission, AttemptResult, AttemptStart } from '@/types/api'
import { QuizPlayer, type AnswerDraft } from './QuizPlayer'

const draftKey = (attemptId: number) => `edusmart-attempt-${attemptId}`

export default function QuizPlayerPage() {
  const quizId = Number(useParams().quizId)
  const navigate = useNavigate()
  const qc = useQueryClient()

  // A query (not an effect) so React Query deduplicates the POST: starting is idempotent server-side
  // (an open attempt is resumed), and we never fire it twice.
  const start = useQuery({
    queryKey: ['attempt-start', quizId],
    queryFn: () => api.post<AttemptStart>(`/quizzes/${quizId}/attempts`).then((r) => r.data),
    staleTime: Infinity, gcTime: 0, retry: false,
  })

  const submit = useMutation({
    mutationFn: (answers: AnswerSubmission[]) =>
      api.post<AttemptResult>(`/attempts/${start.data!.attemptId}/submit`, { answers }).then((r) => r.data),
    onSuccess: (result) => {
      sessionStorage.removeItem(draftKey(result.id))
      for (const key of [['student-quiz', quizId], ['student-quizzes', result.courseId], ['analytics', 'me'], ['learning-path', result.courseId], ['recommendations'], ['my-attempts'], ['notifications']]) {
        qc.invalidateQueries({ queryKey: key })
      }
      navigate(`/attempts/${result.id}`, { replace: true })
    },
    onError: (e) => toast.error(errorMessage(e)),
  })

  if (start.isLoading) return <SkeletonList rows={4} />
  if (start.error || !start.data) return <ErrorState error={start.error} />
  const saved = sessionStorage.getItem(draftKey(start.data.attemptId))

  return (
    <>
      <div className="mb-8 border-b border-line pb-4">
        <p className="eyebrow">Attempt {start.data.attemptNumber}</p>
        <h1 className="text-3xl font-semibold">{start.data.quiz.title}</h1>
      </div>
      <QuizPlayer start={start.data} submitting={submit.isPending} onSubmit={(a) => submit.mutate(a)}
        initialAnswers={saved ? (JSON.parse(saved) as Record<number, AnswerDraft>) : undefined}
        onAnswersChange={(a) => sessionStorage.setItem(draftKey(start.data!.attemptId), JSON.stringify(a))} />
    </>
  )
}
