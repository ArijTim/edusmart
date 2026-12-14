import { Navigate, Outlet, useLocation } from 'react-router'
import { homeFor, useAuth } from './AuthContext'
import type { Role } from '@/types/api'
import { FullPageLoader } from '@/components/ui/feedback'

/** Route guards are a UX convenience: the backend enforces every permission again. */
export function RequireAuth() {
  const { status } = useAuth()
  const location = useLocation()
  if (status === 'loading') return <FullPageLoader />
  if (status === 'anonymous') return <Navigate to="/login" replace state={{ from: location.pathname }} />
  return <Outlet />
}

export function RequireRole({ roles }: { roles: Role[] }) {
  const { user } = useAuth()
  if (!user) return null
  if (!roles.includes(user.role)) return <Navigate to={homeFor(user.role)} replace />
  return <Outlet />
}

export function RedirectIfAuthenticated() {
  const { status, user } = useAuth()
  if (status === 'loading') return <FullPageLoader />
  if (user) return <Navigate to={homeFor(user.role)} replace />
  return <Outlet />
}
