import { cn } from '@/lib/utils'
import type { SkillLevel } from '@/types/api'

/**
 * Signature element: a mastery bar graduated at the skill model's real thresholds
 * (WEAK < 50 % ≤ DEVELOPING < 80 % ≤ PROFICIENT), so the student sees how far the next level is.
 */
export function MasteryBar({ value, level, className, showTicks = true }: {
  value: number; level?: SkillLevel; className?: string; showTicks?: boolean
}) {
  const v = Math.max(0, Math.min(1, value))
  const lvl = level ?? (v < 0.5 ? 'WEAK' : v < 0.8 ? 'DEVELOPING' : 'PROFICIENT')
  const fill = { WEAK: 'bg-rose', DEVELOPING: 'bg-amber', PROFICIENT: 'bg-emerald' }[lvl]
  return (
    <div className={cn('relative h-2.5 w-full rounded-full bg-surface-2', className)}
      role="meter" aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(v * 100)} aria-label={`Mastery ${Math.round(v * 100)}%, ${lvl.toLowerCase()}`}>
      <div className={cn('h-full rounded-full transition-[width] duration-700', fill)} style={{ width: `${v * 100}%` }} />
      {showTicks && [50, 80].map((t) => (
        <span key={t} className="absolute -top-1 h-[18px] w-px bg-ink/25" style={{ left: `${t}%` }} aria-hidden />
      ))}
    </div>
  )
}

export function ProgressBar({ value, className, tone = 'accent' }: { value: number; className?: string; tone?: 'accent' | 'emerald' }) {
  const v = Math.max(0, Math.min(100, value))
  return (
    <div className={cn('h-2 w-full overflow-hidden rounded-full bg-surface-2', className)} role="progressbar"
      aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(v)}>
      <div className={cn('h-full rounded-full transition-[width] duration-700', tone === 'emerald' ? 'bg-emerald' : 'bg-accent')} style={{ width: `${v}%` }} />
    </div>
  )
}

/** Circular progress for course completion. */
export function ProgressRing({ value, size = 64, label }: { value: number; size?: number; label?: string }) {
  const r = (size - 8) / 2
  const c = 2 * Math.PI * r
  const v = Math.max(0, Math.min(100, value))
  return (
    <div className="relative inline-grid place-items-center" style={{ width: size, height: size }} role="img" aria-label={label ?? `${Math.round(v)}% complete`}>
      <svg width={size} height={size} className="-rotate-90">
        <circle cx={size / 2} cy={size / 2} r={r} fill="none" strokeWidth={6} className="stroke-surface-2" />
        <circle cx={size / 2} cy={size / 2} r={r} fill="none" strokeWidth={6} strokeLinecap="round"
          className={v >= 100 ? 'stroke-emerald' : 'stroke-accent'} strokeDasharray={c} strokeDashoffset={c * (1 - v / 100)}
          style={{ transition: 'stroke-dashoffset .8s ease' }} />
      </svg>
      <span className="numeric absolute text-xs font-semibold">{Math.round(v)}%</span>
    </div>
  )
}
