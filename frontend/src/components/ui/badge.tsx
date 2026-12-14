import { cva, type VariantProps } from 'class-variance-authority'
import type { ComponentProps } from 'react'
import { cn } from '@/lib/utils'

const badgeVariants = cva('inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[0.7rem] font-semibold tracking-wide whitespace-nowrap', {
  variants: {
    tone: {
      neutral: 'bg-surface-2 text-muted',
      navy: 'bg-navy-950 text-white dark:bg-accent/20 dark:text-accent',
      accent: 'bg-accent-soft text-[#1d4ed8] dark:bg-accent/20 dark:text-accent',
      emerald: 'bg-emerald-soft text-[#047857] dark:bg-emerald/15 dark:text-emerald',
      amber: 'bg-amber-soft text-[#b45309] dark:bg-amber/15 dark:text-amber',
      rose: 'bg-rose-soft text-rose dark:bg-rose/15',
    },
  },
  defaultVariants: { tone: 'neutral' },
})

export function Badge({ className, tone, ...props }: ComponentProps<'span'> & VariantProps<typeof badgeVariants>) {
  return <span className={cn(badgeVariants({ tone }), className)} {...props} />
}

type Tone = VariantProps<typeof badgeVariants>['tone']
const STATUS_TONES: Record<string, Tone> = {
  PUBLISHED: 'emerald', DRAFT: 'amber', ARCHIVED: 'neutral', ACTIVE: 'accent', COMPLETED: 'emerald', DROPPED: 'neutral',
  GRADED: 'emerald', PENDING_REVIEW: 'amber', IN_PROGRESS: 'accent', SUCCEEDED: 'emerald', FAILED: 'rose', PENDING: 'amber',
  HIGH: 'rose', MEDIUM: 'amber', LOW: 'neutral', WEAK: 'rose', DEVELOPING: 'amber', PROFICIENT: 'emerald',
}

export function StatusBadge({ status, className }: { status: string; className?: string }) {
  return <Badge tone={STATUS_TONES[status] ?? 'neutral'} className={className}>{status.replaceAll('_', ' ').toLowerCase()}</Badge>
}
