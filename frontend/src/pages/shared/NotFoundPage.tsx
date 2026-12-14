import { Link } from 'react-router'
import { homeFor, useAuth } from '@/auth/AuthContext'
import { Button } from '@/components/ui/button'

export default function NotFoundPage() {
  const { user } = useAuth()
  return (
    <div className="mx-auto max-w-md py-24 text-center">
      <p className="numeric font-display text-8xl font-semibold text-line">404</p>
      <h1 className="mt-4 text-2xl font-semibold">This page does not exist</h1>
      <p className="mt-2 text-muted">The link may be outdated, or the content is not available to your account.</p>
      <Button className="mt-8" asChild><Link to={user ? homeFor(user.role) : '/login'}>Back to my home</Link></Button>
    </div>
  )
}
