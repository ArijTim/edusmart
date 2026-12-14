import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { homeFor, useAuth } from '@/auth/AuthContext'
import { Button } from '@/components/ui/button'
import { Field, Input } from '@/components/ui/form'
import { errorMessage, statusOf } from '@/lib/api'
import { AuthLayout } from './AuthLayout'

export function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [formError, setFormError] = useState<string | null>(null)
  const [pending, setPending] = useState(false)

  async function submit(e: FormEvent) {
    e.preventDefault()
    const next: Record<string, string> = {}
    if (!/^\S+@\S+\.\S+$/.test(email)) next.email = 'Enter a valid e-mail address'
    if (!password) next.password = 'Enter your password'
    setErrors(next)
    setFormError(null)
    if (Object.keys(next).length) return
    setPending(true)
    try {
      const user = await login(email.trim(), password)
      const from = (location.state as { from?: string } | null)?.from
      navigate(from && from !== '/' ? from : homeFor(user.role), { replace: true })
    } catch (err) {
      setFormError(statusOf(err) === 401 ? 'Incorrect e-mail or password.' : errorMessage(err))
    } finally {
      setPending(false)
    }
  }

  return (
    <AuthLayout>
      <p className="eyebrow mb-2">Welcome back</p>
      <h2 className="text-3xl font-semibold">Sign in to EduSmart</h2>
      <p className="mt-2 text-sm text-muted">
        New here? <Link to="/register" className="font-semibold text-accent hover:underline">Create a student account</Link>
      </p>
      <form onSubmit={submit} noValidate className="mt-8 space-y-5">
        {formError && <p role="alert" className="rounded-lg border border-rose/30 bg-rose-soft px-3 py-2 text-sm text-rose dark:bg-rose/10">{formError}</p>}
        <Field label="E-mail" error={errors.email}>
          {(p) => <Input {...p} type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} />}
        </Field>
        <Field label="Password" error={errors.password}>
          {(p) => <Input {...p} type="password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} />}
        </Field>
        <Button type="submit" size="lg" className="w-full" loading={pending}>Sign in</Button>
      </form>
    </AuthLayout>
  )
}
