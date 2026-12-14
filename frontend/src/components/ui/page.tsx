import type { ReactNode } from 'react'
import { cn } from '@/lib/utils'

export function PageHeader({ eyebrow, title, description, actions, className }: {
  eyebrow?: ReactNode; title: ReactNode; description?: ReactNode; actions?: ReactNode; className?: string
}) {
  return (
    <header className={cn('mb-8 flex flex-wrap items-end justify-between gap-4 border-b border-line pb-6', className)}>
      <div className="min-w-0 animate-rise">
        {eyebrow && <p className="eyebrow mb-2">{eyebrow}</p>}
        <h1 className="text-3xl font-semibold text-ink md:text-[2.4rem] md:leading-tight">{title}</h1>
        {description && <p className="mt-2 max-w-2xl text-[0.95rem] text-muted">{description}</p>}
      </div>
      {actions && <div className="flex flex-wrap gap-2">{actions}</div>}
    </header>
  )
}

export function StatCard({ label, value, hint, accent = 'navy', icon }: {
  label: string; value: ReactNode; hint?: ReactNode; accent?: 'navy' | 'accent' | 'emerald' | 'amber'; icon?: ReactNode
}) {
  const bar = { navy: 'bg-navy-950 dark:bg-accent', accent: 'bg-accent', emerald: 'bg-emerald', amber: 'bg-amber' }[accent]
  return (
    <div className="relative overflow-hidden rounded-2xl border border-line bg-surface px-5 py-4">
      <span className={cn('absolute inset-y-4 left-0 w-1 rounded-r', bar)} aria-hidden />
      <div className="flex items-start justify-between gap-3">
        <p className="eyebrow">{label}</p>
        {icon && <span className="text-muted [&_svg]:size-4">{icon}</span>}
      </div>
      <p className="numeric mt-2 text-[1.9rem] leading-none font-semibold text-ink">{value}</p>
      {hint && <p className="mt-2 text-xs text-muted">{hint}</p>}
    </div>
  )
}
