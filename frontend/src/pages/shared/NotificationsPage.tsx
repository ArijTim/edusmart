import { Bell, CheckCheck } from 'lucide-react'
import { useState } from 'react'
import { useNavigate } from 'react-router'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { EmptyState, ErrorState, SkeletonList } from '@/components/ui/feedback'
import { PageHeader } from '@/components/ui/page'
import { useMarkAllRead, useMarkRead, useNotifications } from '@/hooks/notifications'
import { cn, formatDate, humanize } from '@/lib/utils'

export default function NotificationsPage() {
  const [unreadOnly, setUnreadOnly] = useState(false)
  const [page, setPage] = useState(0)
  const list = useNotifications(unreadOnly, page, 20)
  const markRead = useMarkRead()
  const markAll = useMarkAllRead()
  const navigate = useNavigate()
  return (
    <>
      <PageHeader eyebrow="Inbox" title="Notifications"
        actions={<>
          <Button variant={unreadOnly ? 'primary' : 'outline'} size="sm" onClick={() => { setUnreadOnly(!unreadOnly); setPage(0) }}>{unreadOnly ? 'Showing unread' : 'Show unread only'}</Button>
          <Button variant="outline" size="sm" loading={markAll.isPending} onClick={() => markAll.mutate()}><CheckCheck /> Mark all read</Button>
        </>} />
      {list.isLoading && <SkeletonList rows={4} />}
      {list.error && <ErrorState error={list.error} />}
      {list.data?.content.length === 0 && <EmptyState icon={<Bell />} title="No notification">Enrollments, new quizzes, results and recommendations will show up here.</EmptyState>}
      <ul className="stagger space-y-2">
        {list.data?.content.map((n) => (
          <li key={n.id}>
            <button className={cn('flex w-full gap-4 rounded-2xl border border-line bg-surface p-4 text-left hover:border-accent', !n.read && 'border-l-4 border-l-accent')}
              onClick={() => { if (!n.read) markRead.mutate(n.id); if (n.link) navigate(n.link) }}>
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center gap-2"><span className="font-semibold">{n.title}</span><Badge>{humanize(n.type)}</Badge>{!n.read && <Badge tone="accent">new</Badge>}</div>
                <p className="mt-1 text-sm text-muted">{n.message}</p>
              </div>
              <span className="numeric shrink-0 text-xs text-muted">{formatDate(n.createdAt, true)}</span>
            </button>
          </li>
        ))}
      </ul>
      {list.data && list.data.totalPages > 1 && (
        <div className="mt-6 flex justify-center gap-2">
          <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button>
          <Button size="sm" variant="outline" disabled={page + 1 >= list.data.totalPages} onClick={() => setPage(page + 1)}>Next</Button>
        </div>
      )}
    </>
  )
}
