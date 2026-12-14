import type { ComponentProps } from 'react'
import { cn } from '@/lib/utils'

export function Card({ className, ...props }: ComponentProps<'div'>) {
  return <div className={cn('rounded-2xl border border-line bg-surface shadow-[0_1px_0_rgb(15_23_42/0.04)]', className)} {...props} />
}

export function CardHeader({ className, eyebrow, title, action, ...props }: ComponentProps<'div'> & {
  eyebrow?: React.ReactNode; title?: React.ReactNode; action?: React.ReactNode
}) {
  return (
    <div className={cn('flex items-start justify-between gap-4 px-6 pt-5', className)} {...props}>
      <div className="min-w-0">
        {eyebrow && <p className="eyebrow mb-1">{eyebrow}</p>}
        {title && <h2 className="text-lg font-semibold">{title}</h2>}
        {props.children}
      </div>
      {action}
    </div>
  )
}

export function CardBody({ className, ...props }: ComponentProps<'div'>) {
  return <div className={cn('px-6 py-5', className)} {...props} />
}
