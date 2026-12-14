import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { useAuth } from '@/auth/AuthContext'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardBody, CardHeader } from '@/components/ui/card'
import { ErrorState, SkeletonList } from '@/components/ui/feedback'
import { Field, Input, Textarea } from '@/components/ui/form'
import { PageHeader } from '@/components/ui/page'
import { useApiMutation } from '@/hooks/mutate'
import { get } from '@/hooks/queries'
import { api, fieldErrors } from '@/lib/api'
import { formatDate } from '@/lib/utils'
import type { Profile } from '@/types/api'

export default function ProfilePage() {
  const profile = useQuery({ queryKey: ['profile'], queryFn: () => get<Profile>('/users/me') })
  if (profile.isLoading) return <SkeletonList rows={4} />
  if (profile.error || !profile.data) return <ErrorState error={profile.error} />
  return (
    <>
      <PageHeader eyebrow="Account" title="Your profile" />
      <div className="grid gap-6 lg:grid-cols-[1.5fr_1fr]">
        <ProfileForm p={profile.data} />
        <PasswordForm />
      </div>
    </>
  )
}

function ProfileForm({ p }: { p: Profile }) {
  const { setUser } = useAuth()
  const [f, setF] = useState({
    firstName: p.user.firstName, lastName: p.user.lastName, bio: p.bio ?? '', educationLevel: p.educationLevel ?? '',
    learningGoal: p.learningGoal ?? '', expertise: p.expertise ?? '', website: p.website ?? '',
  })
  const save = useApiMutation((body: typeof f) => api.put<Profile>('/users/me', body).then((r) => r.data),
    { invalidate: [['profile']], success: 'Profile saved', onSuccess: (res) => setUser(res.user) })
  const errors = fieldErrors(save.error)
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => setF({ ...f, [k]: e.target.value })
  const student = p.user.role === 'STUDENT'
  return (
    <Card>
      <CardHeader eyebrow={<span className="flex items-center gap-2">{p.user.email} <Badge tone="accent">{p.user.role.toLowerCase()}</Badge></span>}
        title="Personal information" action={<span className="numeric text-xs text-muted">member since {formatDate(p.user.createdAt)}</span>} />
      <CardBody>
        <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); save.mutate(f) }}>
          <div className="grid gap-4 sm:grid-cols-2">
            <Field label="First name" error={errors.firstName}>{(x) => <Input {...x} value={f.firstName} onChange={set('firstName')} />}</Field>
            <Field label="Last name" error={errors.lastName}>{(x) => <Input {...x} value={f.lastName} onChange={set('lastName')} />}</Field>
          </div>
          <Field label="Bio" error={errors.bio}>{(x) => <Textarea {...x} className="min-h-24" maxLength={1000} value={f.bio} onChange={set('bio')} />}</Field>
          {student ? (
            <div className="grid gap-4 sm:grid-cols-2">
              <Field label="Education level" error={errors.educationLevel}>{(x) => <Input {...x} maxLength={80} value={f.educationLevel} onChange={set('educationLevel')} />}</Field>
              <Field label="Learning goal" error={errors.learningGoal}>{(x) => <Input {...x} maxLength={500} value={f.learningGoal} onChange={set('learningGoal')} />}</Field>
            </div>
          ) : (
            <div className="grid gap-4 sm:grid-cols-2">
              <Field label="Expertise" error={errors.expertise}>{(x) => <Input {...x} maxLength={255} value={f.expertise} onChange={set('expertise')} />}</Field>
              <Field label="Website" error={errors.website}>{(x) => <Input {...x} type="url" value={f.website} onChange={set('website')} />}</Field>
            </div>
          )}
          <div className="flex justify-end"><Button type="submit" loading={save.isPending}>Save profile</Button></div>
        </form>
      </CardBody>
    </Card>
  )
}

function PasswordForm() {
  const { logout } = useAuth()
  const [f, setF] = useState({ currentPassword: '', newPassword: '', confirm: '' })
  const [mismatch, setMismatch] = useState(false)
  const change = useApiMutation((body: { currentPassword: string; newPassword: string }) => api.put('/users/me/password', body),
    // The server revokes every session on password change, so we sign out here too.
    { success: 'Password changed — please sign in again with your new password', onSuccess: () => logout() })
  const errors = fieldErrors(change.error)
  return (
    <Card className="h-fit">
      <CardHeader eyebrow="Security" title="Change password" />
      <CardBody>
        <form className="space-y-4" onSubmit={(e) => {
          e.preventDefault()
          const bad = f.newPassword !== f.confirm
          setMismatch(bad)
          if (!bad) change.mutate({ currentPassword: f.currentPassword, newPassword: f.newPassword })
        }}>
          <Field label="Current password" error={errors.currentPassword}>{(x) => <Input {...x} type="password" autoComplete="current-password" value={f.currentPassword} onChange={(e) => setF({ ...f, currentPassword: e.target.value })} />}</Field>
          <Field label="New password" error={errors.newPassword} hint="At least 8 characters, with a letter and a digit">{(x) => <Input {...x} type="password" autoComplete="new-password" value={f.newPassword} onChange={(e) => setF({ ...f, newPassword: e.target.value })} />}</Field>
          <Field label="Confirm new password" error={mismatch ? 'Passwords do not match' : undefined}>{(x) => <Input {...x} type="password" autoComplete="new-password" value={f.confirm} onChange={(e) => setF({ ...f, confirm: e.target.value })} />}</Field>
          <Button type="submit" className="w-full" loading={change.isPending} disabled={!f.currentPassword || !f.newPassword}>Update password</Button>
        </form>
      </CardBody>
    </Card>
  )
}
