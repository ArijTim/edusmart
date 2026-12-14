import { useQuery } from '@tanstack/react-query'
import { ArrowRight, History, ShieldCheck, Sparkles } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { toast } from 'sonner'
import { StatusBadge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { Checkbox, Field, Input, Select } from '@/components/ui/form'
import { PageHeader } from '@/components/ui/page'
import { useApiMutation } from '@/hooks/mutate'
import { get } from '@/hooks/queries'
import { api, errorMessage, fieldErrors, statusOf } from '@/lib/api'
import { humanize, timeAgo } from '@/lib/utils'
import type { CourseCard, CourseContent, Difficulty, GenerateQuizRequest, Generation, GenerationResult, Page, QuestionType } from '@/types/api'

const TYPES: QuestionType[] = ['SINGLE_CHOICE', 'MULTIPLE_SELECT', 'TRUE_FALSE', 'SHORT_ANSWER']

export default function AiQuizGeneratorPage() {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const courses = useQuery({ queryKey: ['teacher-courses'], queryFn: () => get<Page<CourseCard>>('/teacher/courses', { size: 100 }) })
  const history = useQuery({ queryKey: ['ai-generations'], queryFn: () => get<Generation[]>('/teacher/ai/quiz-generations') })
  const [f, setF] = useState<GenerateQuizRequest>({
    courseId: Number(params.get('courseId')) || 0, moduleId: null, lessonId: null, topic: '', difficulty: 'MEDIUM',
    questionCount: 5, questionTypes: ['SINGLE_CHOICE', 'TRUE_FALSE'], title: '',
  })
  const courseId = f.courseId || courses.data?.content[0]?.id || 0
  const content = useQuery({ queryKey: ['content', courseId], queryFn: () => get<CourseContent>(`/teacher/courses/${courseId}/content`), enabled: !!courseId })
  const lessons = content.data?.modules.find((m) => m.id === f.moduleId)?.lessons ?? []

  const generate = useApiMutation((r: GenerateQuizRequest) => api.post<GenerationResult>('/teacher/ai/quiz-generations', r, { timeout: 150_000 }).then((x) => x.data), {
    invalidate: [['ai-generations'], ['teacher-quizzes', courseId]],
    onSuccess: (res) => {
      toast.success(`Draft created: ${res.questionsCreated} question(s)${res.questionsRejected ? `, ${res.questionsRejected} rejected by validation` : ''}`)
      navigate(`/teacher/quizzes/${res.quizId}`)
    },
  })
  const errors = fieldErrors(generate.error)
  const submit = (e: FormEvent) => {
    e.preventDefault()
    generate.mutate({ ...f, courseId, topic: f.topic.trim(), title: f.title?.trim() || undefined })
  }
  const toggleType = (t: QuestionType) => setF({ ...f, questionTypes: f.questionTypes.includes(t) ? f.questionTypes.filter((x) => x !== t) : [...f.questionTypes, t] })

  return (
    <>
      <PageHeader eyebrow="AI assistant" title="Generate a quiz draft"
        description="The AI drafts questions from your own lesson content. You review, edit and publish — nothing reaches students automatically." />
      <div className="grid gap-6 lg:grid-cols-[1.4fr_1fr]">
        <Card>
          <CardBody>
            <form onSubmit={submit} className="space-y-5">
              <div className="grid gap-4 sm:grid-cols-3">
                <Field label="Course" error={errors.courseId}>{(p) => (
                  <Select {...p} value={courseId} onChange={(e) => setF({ ...f, courseId: Number(e.target.value), moduleId: null, lessonId: null })}>
                    {courses.data?.content.map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
                  </Select>
                )}</Field>
                <Field label="Module (optional)">{(p) => (
                  <Select {...p} value={f.moduleId ?? ''} onChange={(e) => setF({ ...f, moduleId: e.target.value ? Number(e.target.value) : null, lessonId: null })}>
                    <option value="">Whole course</option>
                    {content.data?.modules.map((m) => <option key={m.id} value={m.id}>{m.title}</option>)}
                  </Select>
                )}</Field>
                <Field label="Lesson (optional)">{(p) => (
                  <Select {...p} value={f.lessonId ?? ''} disabled={!f.moduleId} onChange={(e) => setF({ ...f, lessonId: e.target.value ? Number(e.target.value) : null })}>
                    <option value="">—</option>
                    {lessons.map((l) => <option key={l.id} value={l.id}>{l.title}</option>)}
                  </Select>
                )}</Field>
              </div>
              <Field label="Topic" error={errors.topic} hint="What the questions should assess, e.g. “polymorphism and method overriding”">
                {(p) => <Input {...p} maxLength={255} value={f.topic} onChange={(e) => setF({ ...f, topic: e.target.value })} />}
              </Field>
              <div className="grid gap-4 sm:grid-cols-3">
                <Field label="Difficulty">{(p) => (
                  <Select {...p} value={f.difficulty} onChange={(e) => setF({ ...f, difficulty: e.target.value as Difficulty })}>
                    <option value="EASY">Easy</option><option value="MEDIUM">Medium</option><option value="HARD">Hard</option>
                  </Select>
                )}</Field>
                <Field label="Number of questions" error={errors.questionCount}>{(p) => (
                  <Input {...p} type="number" min={1} max={20} value={f.questionCount} onChange={(e) => setF({ ...f, questionCount: Number(e.target.value) })} />
                )}</Field>
                <Field label="Quiz title (optional)">{(p) => <Input {...p} maxLength={200} value={f.title} onChange={(e) => setF({ ...f, title: e.target.value })} />}</Field>
              </div>
              <fieldset>
                <legend className="mb-2 text-sm font-semibold">Question types</legend>
                <div className="flex flex-wrap gap-5">{TYPES.map((t) => <Checkbox key={t} label={humanize(t)} checked={f.questionTypes.includes(t)} onChange={() => toggleType(t)} />)}</div>
                {errors.questionTypes && <p className="mt-1 text-xs text-rose">{errors.questionTypes}</p>}
              </fieldset>
              {generate.error && (
                <p role="alert" className="rounded-lg bg-rose-soft px-3 py-2 text-sm text-rose dark:bg-rose/10">
                  {statusOf(generate.error) === 502 ? 'The AI service could not produce a valid quiz this time. Nothing was created — please try again or adjust the topic.' : errorMessage(generate.error)}
                </p>
              )}
              <Button type="submit" size="lg" className="w-full" loading={generate.isPending}
                disabled={!courseId || !f.topic.trim() || f.questionTypes.length === 0}>
                <Sparkles /> {generate.isPending ? 'Generating and validating…' : 'Generate draft quiz'}
              </Button>
            </form>
          </CardBody>
        </Card>
        <div className="space-y-6">
          <Card className="overflow-hidden">
            <div className="ledger-grid bg-navy-950 p-6 text-white">
              <p className="eyebrow !text-emerald mb-2 flex items-center gap-1.5"><ShieldCheck className="size-3.5" /> Guardrails</p>
              <ul className="space-y-2 text-sm text-slate-300">
                <li>Only your course's lesson text is sent — never student data.</li>
                <li>Every question is validated twice (AI service, then server rules); invalid ones are dropped.</li>
                <li>The result is always a <strong className="text-white">draft</strong> you must review and publish.</li>
                <li>Limited to 20 generations per hour per teacher.</li>
              </ul>
            </div>
          </Card>
          <Card>
            <CardHeader eyebrow={<span className="flex items-center gap-1.5"><History className="size-3.5" /> History</span>} title="Recent generations" />
            <CardBody>
              {history.data?.length === 0 && <p className="text-sm text-muted">No generation yet.</p>}
              <ul className="divide-y divide-line">
                {history.data?.slice(0, 8).map((g) => (
                  <li key={g.id} className="py-3 text-sm">
                    <div className="flex items-center gap-2">
                      <span className="flex-1 truncate font-semibold">{g.topic}</span><StatusBadge status={g.status} />
                    </div>
                    <p className="numeric text-xs text-muted">{g.courseTitle} · {g.questionCount} q · {g.provider}/{g.model} · {timeAgo(g.createdAt)}</p>
                    {g.errorMessage && <p className="text-xs text-rose">{g.errorMessage}</p>}
                    {g.quizId && <Link to={`/teacher/quizzes/${g.quizId}`} className="mt-1 inline-flex items-center gap-1 text-xs font-semibold text-accent">Open draft <ArrowRight className="size-3" /></Link>}
                  </li>
                ))}
              </ul>
            </CardBody>
          </Card>
        </div>
      </div>
    </>
  )
}
