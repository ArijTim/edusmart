import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Plus, Search, UserCheck, UserX } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useAuth } from '@/auth/AuthContext'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { Field, Input, Select } from '@/components/ui/form'
import { PageHeader } from '@/components/ui/page'
import { useApiMutation } from '@/hooks/mutate'
import { get } from '@/hooks/queries'
import { api, fieldErrors } from '@/lib/api'
import { formatDate, timeAgo } from '@/lib/utils'
import type { Page, Role, User } from '@/types/api'

export default function AdminUsersPage() {
  const { user: me } = useAuth()
  const [role, setRole] = useState('')
  const [q, setQ] = useState('')
  const [debounced, setDebounced] = useState('')
  const [page, setPage] = useState(0)
  const [open, setOpen] = useState(false)
  useEffect(() => { const t = setTimeout(() => { setDebounced(q.trim()); setPage(0) }, 300); return () => clearTimeout(t) }, [q])
  const params = { role: role || undefined, q: debounced || undefined, page, size: 15 }
  const users = useQuery({ queryKey: ['admin-users', params], queryFn: () => get<Page<User>>('/admin/users', params), placeholderData: keepPreviousData })
  const setStatus = useApiMutation(({ id, enabled }: { id: number; enabled: boolean }) => api.patch(`/admin/users/${id}/status`, { enabled }),
    { invalidate: [['admin-users']], success: 'Account updated' })

  return (
    <>
      <PageHeader eyebrow="Administration" title="Users" description="Create teacher or admin accounts. Disabling an account revokes its sessions; an access token already issued expires within 15 minutes."
        actions={<Button onClick={() => setOpen(true)}><Plus /> New user</Button>} />
      <div className="mb-4 grid gap-3 sm:grid-cols-[1fr_12rem]">
        <label className="relative"><span className="sr-only">Search users</span>
          <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted" />
          <Input className="pl-9" placeholder="Search name or e-mail…" value={q} onChange={(e) => setQ(e.target.value)} />
        </label>
        <Select aria-label="Role" value={role} onChange={(e) => { setRole(e.target.value); setPage(0) }}>
          <option value="">All roles</option><option value="STUDENT">Students</option><option value="TEACHER">Teachers</option><option value="ADMIN">Admins</option>
        </Select>
      </div>
      {users.isLoading && <SkeletonList rows={4} />}
      {users.error && <ErrorState error={users.error} onRetry={() => users.refetch()} />}
      {users.data && (
        <div className="overflow-x-auto rounded-2xl border border-line bg-surface">
          <table className="w-full text-sm">
            <thead><tr className="eyebrow border-b border-line text-left"><th className="px-5 py-3">User</th><th>Role</th><th>Status</th><th>Created</th><th>Last login</th><th className="pr-5" /></tr></thead>
            <tbody>
              {users.data.content.map((u) => (
                <tr key={u.id} className="border-b border-line last:border-0">
                  <td className="px-5 py-3"><p className="font-semibold">{u.fullName}</p><p className="text-xs text-muted">{u.email}</p></td>
                  <td><Badge tone={u.role === 'ADMIN' ? 'navy' : u.role === 'TEACHER' ? 'accent' : 'neutral'}>{u.role.toLowerCase()}</Badge></td>
                  <td>{u.enabled ? <Badge tone="emerald">active</Badge> : <Badge tone="rose">disabled</Badge>}</td>
                  <td className="numeric text-muted">{formatDate(u.createdAt)}</td>
                  <td className="numeric text-muted">{u.lastLoginAt ? timeAgo(u.lastLoginAt) : 'never'}</td>
                  <td className="pr-5 text-right">
                    {u.id !== me?.id && (u.enabled
                      ? <Button size="sm" variant="ghost" onClick={() => setStatus.mutate({ id: u.id, enabled: false })}><UserX /> Disable</Button>
                      : <Button size="sm" variant="ghost" onClick={() => setStatus.mutate({ id: u.id, enabled: true })}><UserCheck /> Enable</Button>)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <div className="flex items-center justify-between border-t border-line px-5 py-3 text-sm">
            <span className="numeric text-muted">{users.data.totalElements} user(s)</span>
            <span className="flex gap-2">
              <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button>
              <Button size="sm" variant="outline" disabled={page + 1 >= users.data.totalPages} onClick={() => setPage(page + 1)}>Next</Button>
            </span>
          </div>
        </div>
      )}
      {open && <CreateUserDialog onClose={() => setOpen(false)} />}
    </>
  )
}

function CreateUserDialog({ onClose }: { onClose: () => void }) {
  const [f, setF] = useState({ email: '', password: '', firstName: '', lastName: '', role: 'TEACHER' as Role })
  const create = useApiMutation((body: typeof f) => api.post('/admin/users', body), { invalidate: [['admin-users']], success: 'Account created', onSuccess: onClose })
  const errors = fieldErrors(create.error)
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) => setF({ ...f, [k]: e.target.value })
  return (
    <Dialog open onOpenChange={onClose} title="New user account" description="Share the initial password through a secure channel; the user can change it from their profile.">
      <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); create.mutate({ ...f, email: f.email.trim() }) }}>
        <div className="grid grid-cols-2 gap-3">
          <Field label="First name" error={errors.firstName}>{(p) => <Input {...p} value={f.firstName} onChange={set('firstName')} />}</Field>
          <Field label="Last name" error={errors.lastName}>{(p) => <Input {...p} value={f.lastName} onChange={set('lastName')} />}</Field>
        </div>
        <Field label="E-mail" error={errors.email}>{(p) => <Input {...p} type="email" value={f.email} onChange={set('email')} />}</Field>
        <Field label="Initial password" error={errors.password} hint="At least 8 characters, with a letter and a digit">{(p) => <Input {...p} type="password" autoComplete="new-password" value={f.password} onChange={set('password')} />}</Field>
        <Field label="Role">{(p) => (
          <Select {...p} value={f.role} onChange={set('role')}><option value="TEACHER">Teacher</option><option value="STUDENT">Student</option><option value="ADMIN">Admin</option></Select>
        )}</Field>
        <div className="flex justify-end gap-2"><Button type="button" variant="outline" onClick={onClose}>Cancel</Button><Button type="submit" loading={create.isPending}>Create account</Button></div>
      </form>
    </Dialog>
  )
}
