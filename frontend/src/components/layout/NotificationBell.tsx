import { Popover } from 'radix-ui'
import { Bell, CheckCheck } from 'lucide-react'
import { Link, useNavigate } from 'react-router'
import { Button } from '@/components/ui/button'
import { useMarkAllRead, useMarkRead, useNotifications, useUnreadCount } from '@/hooks/notifications'
import { cn, timeAgo } from '@/lib/utils'

export function NotificationBell() {
  const { data: count = 0 } = useUnreadCount()
  return (
    <Popover.Root>
      <Popover.Trigger asChild>
        <Button variant="ghost" size="icon" aria-label={`Notifications${count ? `, ${count} unread` : ''}`} className="relative">
          <Bell />
          {count > 0 && (
            <span className="numeric absolute -top-0.5 -right-0.5 grid h-4 min-w-4 place-items-center rounded-full bg-amber px-1 text-[0.6rem] font-bold text-navy-950">
              {count > 99 ? '99+' : count}
            </span>
          )}
        </Button>
      </Popover.Trigger>
      <Popover.Portal>
        <Popover.Content align="end" sideOffset={8} className="z-50 w-[22rem] rounded-2xl border border-line bg-surface shadow-xl">
          <BellPanel />
        </Popover.Content>
      </Popover.Portal>
    </Popover.Root>
  )
}

function BellPanel() {
  const { data, isLoading } = useNotifications(false, 0, 6)
  const markRead = useMarkRead()
  const markAll = useMarkAllRead()
  const navigate = useNavigate()
  return (
    <div>
      <div className="flex items-center justify-between border-b border-line px-4 py-3">
        <p className="font-display font-semibold">Notifications</p>
        <Button variant="ghost" size="sm" onClick={() => markAll.mutate()}><CheckCheck /> Mark all read</Button>
      </div>
      <ul className="max-h-96 overflow-y-auto">
        {isLoading && <li className="px-4 py-6 text-sm text-muted">Loading…</li>}
        {data?.content.length === 0 && <li className="px-4 py-6 text-sm text-muted">You are all caught up.</li>}
        {data?.content.map((n) => (
          <li key={n.id}>
            <button
              className={cn('flex w-full gap-3 px-4 py-3 text-left hover:bg-surface-2', !n.read && 'bg-accent-soft/40 dark:bg-accent/5')}
              onClick={() => { if (!n.read) markRead.mutate(n.id); if (n.link) navigate(n.link) }}>
              <span className={cn('mt-1.5 size-2 shrink-0 rounded-full', n.read ? 'bg-transparent' : 'bg-accent')} aria-hidden />
              <span className="min-w-0">
                <span className="block text-sm font-semibold">{n.title}</span>
                <span className="line-clamp-2 block text-xs text-muted">{n.message}</span>
                <span className="mt-1 block text-[0.7rem] text-muted">{timeAgo(n.createdAt)}</span>
              </span>
            </button>
          </li>
        ))}
      </ul>
      <Link to="/notifications" className="block border-t border-line px-4 py-3 text-center text-sm font-semibold text-accent">
        See all notifications
      </Link>
    </div>
  )
}
