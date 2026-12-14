import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Card, CardBody } from '@/components/ui/card'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { Input, Select } from '@/components/ui/form'
import { PageHeader } from '@/components/ui/page'
import { useApiMutation } from '@/hooks/mutate'
import { get } from '@/hooks/queries'
import { api } from '@/lib/api'
import type { Setting } from '@/types/api'

export default function AdminSettingsPage() {
  const settings = useQuery({ queryKey: ['admin-settings'], queryFn: () => get<Setting[]>('/admin/settings') })
  return (
    <>
      <PageHeader eyebrow="Administration" title="Platform settings" description="Values are validated by the server; unknown keys cannot be written." />
      {settings.isLoading && <SkeletonList rows={4} />}
      {settings.error && <ErrorState error={settings.error} />}
      <Card><CardBody className="divide-y divide-line !py-0">{settings.data?.map((s) => <SettingRow key={s.key} s={s} />)}</CardBody></Card>
    </>
  )
}

function SettingRow({ s }: { s: Setting }) {
  const [value, setValue] = useState(s.value)
  const save = useApiMutation((v: string) => api.put(`/admin/settings/${encodeURIComponent(s.key)}`, { value: v }),
    { invalidate: [['admin-settings'], ['settings', 'public']], success: 'Setting saved' })
  const boolean = s.value === 'true' || s.value === 'false'
  return (
    <form className="grid items-center gap-3 py-4 md:grid-cols-[1fr_16rem_auto]" onSubmit={(e) => { e.preventDefault(); save.mutate(value) }}>
      <div><p className="numeric text-sm font-semibold">{s.key}</p>{s.description && <p className="text-xs text-muted">{s.description}</p>}</div>
      {boolean ? (
        <Select aria-label={s.key} value={value} onChange={(e) => setValue(e.target.value)}><option value="true">Enabled</option><option value="false">Disabled</option></Select>
      ) : <Input aria-label={s.key} value={value} onChange={(e) => setValue(e.target.value)} />}
      <Button type="submit" size="sm" variant="outline" disabled={value === s.value} loading={save.isPending}>Save</Button>
    </form>
  )
}
