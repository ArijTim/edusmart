import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowLeft, ArrowRight, Check, Download, ExternalLink, FileText, Link2, PlayCircle, Target } from 'lucide-react'
import { useEffect } from 'react'
import { Link, useParams } from 'react-router'
import Markdown from 'react-markdown'
import { toast } from 'sonner'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { get } from '@/hooks/queries'
import { api, errorMessage } from '@/lib/api'
import { duration } from '@/lib/utils'
import type { CourseProgress, LessonView, Resource } from '@/types/api'

const HEARTBEAT_SECONDS = 30

/** Sends time-on-task every 30 s, only while the tab is visible. */
function useLessonHeartbeat(lessonId: number, enabled: boolean) {
  useEffect(() => {
    if (!enabled) return
    const timer = setInterval(() => {
      if (document.visibilityState === 'visible') {
        api.post(`/lessons/${lessonId}/time`, { seconds: HEARTBEAT_SECONDS }).catch(() => { /* best effort */ })
      }
    }, HEARTBEAT_SECONDS * 1000)
    return () => clearInterval(timer)
  }, [lessonId, enabled])
}

async function download(r: Resource) {
  try {
    const res = await api.get(`/resources/${r.id}/download`, { responseType: 'blob' })
    const url = URL.createObjectURL(res.data as Blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `${r.title}.pdf`
    a.click()
    URL.revokeObjectURL(url)
  } catch (e) {
    toast.error(errorMessage(e))
  }
}

export default function LessonPage() {
  const { courseId, lessonId } = useParams()
  const id = Number(lessonId)
  const qc = useQueryClient()
  const lesson = useQuery({ queryKey: ['lesson', id], queryFn: () => get<LessonView>(`/lessons/${id}`) })
  useLessonHeartbeat(id, lesson.isSuccess)

  const complete = useMutation({
    mutationFn: () => api.post<CourseProgress>(`/lessons/${id}/complete`).then((r) => r.data),
    onSuccess: (p) => {
      toast.success(`Lesson completed — course ${Math.round(Number(p.progressPercent))}% done`)
      for (const key of [['lesson', id], ['progress', p.courseId], ['enrollments'], ['learning-path', p.courseId], ['analytics', 'me'], ['recommendations']]) {
        qc.invalidateQueries({ queryKey: key })
      }
    },
    onError: (e) => toast.error(errorMessage(e)),
  })

  if (lesson.isLoading) return <SkeletonList rows={5} />
  if (lesson.error || !lesson.data) return <ErrorState error={lesson.error} onRetry={() => lesson.refetch()} />
  const l = lesson.data

  return (
    <div className="grid gap-8 xl:grid-cols-[1fr_18rem]">
      <article className="min-w-0 animate-rise">
        <Link to={`/learn/courses/${courseId}`} className="eyebrow hover:text-accent">← {l.courseTitle} · {l.moduleTitle}</Link>
        <h1 className="mt-3 text-4xl leading-tight font-semibold">{l.title}</h1>
        <p className="numeric mt-2 text-sm text-muted">{l.estimatedMinutes} min read · {duration(l.timeSpentSeconds)} spent so far</p>
        {l.videoUrl && (
          <a href={l.videoUrl} target="_blank" rel="noreferrer noopener" className="mt-6 flex items-center gap-3 rounded-xl border border-line bg-surface p-4 hover:border-accent">
            <PlayCircle className="size-8 text-accent" /><span className="text-sm font-semibold">Watch the lesson video</span><ExternalLink className="ml-auto size-4 text-muted" />
          </a>
        )}
        {/* react-markdown never renders raw HTML: teacher content cannot inject scripts. */}
        <div className="prose-lesson mt-8 rounded-2xl border border-line bg-surface p-6 md:p-10">
          {l.content ? <Markdown>{l.content}</Markdown> : <p className="text-muted">This lesson has no written content.</p>}
        </div>
        <div className="mt-8 flex flex-wrap items-center justify-between gap-3">
          {l.previousLessonId ? <Button variant="outline" asChild><Link to={`/learn/courses/${courseId}/lessons/${l.previousLessonId}`}><ArrowLeft /> Previous</Link></Button> : <span />}
          <div className="flex gap-2">
            {l.completed ? <Badge tone="emerald" className="px-3 py-1.5 text-xs"><Check className="size-3.5" /> Completed</Badge>
              : <Button variant="success" loading={complete.isPending} onClick={() => complete.mutate()}><Check /> Mark as completed</Button>}
            {l.nextLessonId && <Button asChild><Link to={`/learn/courses/${courseId}/lessons/${l.nextLessonId}`}>Next lesson <ArrowRight /></Link></Button>}
          </div>
        </div>
      </article>
      <aside className="space-y-6">
        <Card>
          <CardHeader eyebrow="This lesson covers" />
          <CardBody>
            {l.objectives.length === 0 ? <p className="text-sm text-muted">No objective tagged.</p> : (
              <ul className="space-y-2">{l.objectives.map((o) => (
                <li key={o.id} className="flex gap-2 text-sm"><Target className="mt-0.5 size-4 shrink-0 text-emerald" /><span><span className="numeric text-xs text-muted">{o.code}</span> {o.title}</span></li>
              ))}</ul>
            )}
          </CardBody>
        </Card>
        {l.resources.length > 0 && (
          <Card>
            <CardHeader eyebrow="Resources" />
            <CardBody>
              <ul className="space-y-2">{l.resources.map((r) => (
                <li key={r.id}>
                  {r.type === 'PDF' ? (
                    <button onClick={() => download(r)} className="flex w-full items-center gap-2 text-left text-sm font-medium text-accent hover:underline">
                      <FileText className="size-4" />{r.title}<Download className="ml-auto size-3.5" />
                    </button>
                  ) : (
                    <a href={r.url} target="_blank" rel="noreferrer noopener" className="flex items-center gap-2 text-sm font-medium text-accent hover:underline">
                      {r.type === 'VIDEO' ? <PlayCircle className="size-4" /> : <Link2 className="size-4" />}{r.title}<ExternalLink className="ml-auto size-3.5" />
                    </a>
                  )}
                </li>
              ))}</ul>
            </CardBody>
          </Card>
        )}
      </aside>
    </div>
  )
}
