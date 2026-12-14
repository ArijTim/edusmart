import { useQuery } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { useAuth } from '@/auth/AuthContext'
import { Button } from '@/components/ui/button'
import { Field, Input } from '@/components/ui/form'
import { api, errorMessage, fieldErrors } from '@/lib/api'
import { AuthLayout } from './AuthLayout'

export function RegisterPage() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const settings = useQuery({
    queryKey: ['settings', 'public'],
    queryFn: () => api.get<{ platformName: string; registrationEnabled: boolean }>('/settings/public').then((r) => r.data),
  })
  const [form, setForm] = useState({ firstName: '', lastName: '', email: '', password: '' })
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [formError, setFormError] = useState<string | null>(null)
  const [pending, setPending] = useState(false)
  const set = (k: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement>) => setForm({ ...form, [k]: e.target.value })

  async function submit(e: FormEvent) {
    e.preventDefault()
    const next: Record<string, string> = {}
    if (!form.firstName.trim()) next.firstName = 'Required'
    if (!form.lastName.trim()) next.lastName = 'Required'
    if (!/^\S+@\S+\.\S+$/.test(form.email)) next.email = 'Enter a valid e-mail address'
    if (!/^(?=.*[A-Za-z])(?=.*\d).{8,100}$/.test(form.password)) next.password = 'At least 8 characters, with a letter and a digit'
    setErrors(next)
    setFormError(null)
    if (Object.keys(next).length) return
    setPending(true)
    try {
      await register({ ...form, email: form.email.trim() })
      navigate('/courses', { replace: true })
    } catch (err) {
      setErrors(fieldErrors(err))
      setFormError(errorMessage(err))
    } finally {
      setPending(false)
    }
  }

  const closed = settings.data && !settings.data.registrationEnabled
  return (
    <AuthLayout>
      <p className="eyebrow mb-2">Student account</p>
      <h2 className="text-3xl font-semibold">Start learning</h2>
      <p className="mt-2 text-sm text-muted">
        Already registered? <Link to="/login" className="font-semibold text-accent hover:underline">Sign in</Link>
      </p>
      {closed ? (
        <p className="mt-8 rounded-lg border border-amber/40 bg-amber-soft px-4 py-3 text-sm text-[#92400e]">
          Registration is currently closed by the administrator.
        </p>
      ) : (
        <form onSubmit={submit} noValidate className="mt-8 space-y-5">
          {formError && <p role="alert" className="rounded-lg border border-rose/30 bg-rose-soft px-3 py-2 text-sm text-rose dark:bg-rose/10">{formError}</p>}
          <div className="grid grid-cols-2 gap-4">
            <Field label="First name" error={errors.firstName}>{(p) => <Input {...p} autoComplete="given-name" value={form.firstName} onChange={set('firstName')} />}</Field>
            <Field label="Last name" error={errors.lastName}>{(p) => <Input {...p} autoComplete="family-name" value={form.lastName} onChange={set('lastName')} />}</Field>
          </div>
          <Field label="E-mail" error={errors.email}>{(p) => <Input {...p} type="email" autoComplete="email" value={form.email} onChange={set('email')} />}</Field>
          <Field label="Password" error={errors.password} hint="At least 8 characters, with a letter and a digit">
            {(p) => <Input {...p} type="password" autoComplete="new-password" value={form.password} onChange={set('password')} />}
          </Field>
          <Button type="submit" size="lg" className="w-full" loading={pending}>Create my account</Button>
        </form>
      )}
    </AuthLayout>
  )
}
