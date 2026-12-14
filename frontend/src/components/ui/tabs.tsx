import { Tabs as T } from 'radix-ui'
import type { ComponentProps } from 'react'
import { cn } from '@/lib/utils'

export const Tabs = T.Root
export function TabsList({ className, ...p }: ComponentProps<typeof T.List>) {
  return <T.List className={cn('mb-6 flex gap-1 overflow-x-auto overflow-y-hidden border-b border-line', className)} {...p} />
}
export function TabsTrigger({ className, ...p }: ComponentProps<typeof T.Trigger>) {
  return <T.Trigger className={cn('-mb-px border-b-2 border-transparent px-4 py-2.5 text-sm font-semibold whitespace-nowrap text-muted transition-colors hover:text-ink data-[state=active]:border-accent data-[state=active]:text-ink', className)} {...p} />
}
export const TabsContent = T.Content
