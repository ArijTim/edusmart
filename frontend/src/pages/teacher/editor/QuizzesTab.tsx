import { useQuery } from '@tanstack/react-query'
import { ClipboardList, Plus, Sparkles } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { Badge, StatusBadge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { EmptyState, SkeletonList } from '@/components/ui/feedback'
import { useApiMutation } from '@/hooks/mutate'
import { get } from '@/hooks/queries'
import { api, fieldErrors } from '@/lib/api'
import { humanize, timeAgo } from '@/lib/utils'
import type { CourseContent, QuizEditor, QuizRequest, QuizSummary } from '@/types/api'
import { QuizForm } from '../QuizForm'

export function QuizzesTab({ content }: { content: CourseContent }) {
  const courseId = content.courseId
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const quizzes = useQuery({ queryKey: ['teacher-quizzes', courseId], queryFn: () => get<QuizSummary[]>(`/teacher/courses/${courseId}/quizzes`) })
  const create = useApiMutation((r: QuizRequest) => api.post<QuizEditor>(`/teacher/courses/${courseId}/quizzes`, r).then((x) => x.data),
    { invalidate: [['teacher-quizzes', courseId]], success: 'Draft quiz created', onSuccess: (q) => navigate(`/teacher/quizzes/${q.quiz.id}`) })

  return (
    <div>
      <div className="mb-4 flex flex-wrap justify-end gap-2">
        <Button variant="outline" asChild><Link to={`/teacher/ai-quiz?courseId=${courseId}`}><Sparkles /> Generate with AI</Link></Button>
        <Button onClick={() => setOpen(true)}><Plus /> New quiz</Button>
      </div>
      {quizzes.isLoading && <SkeletonList rows={2} />}
      {quizzes.data?.length === 0 && <EmptyState icon={<ClipboardList />} title="No quiz yet">Create one manually or let the AI draft it for your review.</EmptyState>}
      <div className="grid gap-3">
        {quizzes.data?.map((q) => (
          <Link key={q.id} to={`/teacher/quizzes/${q.id}`} className="flex flex-wrap items-center gap-4 rounded-2xl border border-line bg-surface p-4 hover:border-accent">
            <ClipboardList className="size-6 text-accent" />
            <div className="min-w-0 flex-1">
              <div className="flex flex-wrap items-center gap-2">
                <span className="font-semibold">{q.title}</span>
                <StatusBadge status={q.status} />
                {q.source === 'AI' && <Badge tone="amber"><Sparkles className="size-3" /> AI draft</Badge>}
              </div>
              <p className="numeric text-xs text-muted">{q.questionCount} questions · {Number(q.totalPoints)} pts · {humanize(q.kind)} · {humanize(q.difficulty)} · updated {timeAgo(q.updatedAt)}</p>
            </div>
          </Link>
        ))}
      </div>
      <Dialog open={open} onOpenChange={setOpen} title="New quiz" description="Created as a draft. Students only see it after you publish it." wide>
        <QuizForm content={content} submitLabel="Create draft" pending={create.isPending} errors={fieldErrors(create.error)} onSubmit={(r) => create.mutate(r)} />
      </Dialog>
    </div>
  )
}
