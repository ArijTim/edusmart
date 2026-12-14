import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { api, refreshSession, setSessionExpiredHandler, tokenStore } from '@/lib/api'
import type { AuthResponse, User } from '@/types/api'

type Status = 'loading' | 'authenticated' | 'anonymous'

interface AuthState {
  user: User | null
  status: Status
  login: (email: string, password: string) => Promise<User>
  register: (data: { email: string; password: string; firstName: string; lastName: string }) => Promise<User>
  logout: () => Promise<void>
  setUser: (u: User) => void
}

const AuthContext = createContext<AuthState | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [status, setStatus] = useState<Status>('loading')
  const qc = useQueryClient()

  const clear = useCallback(() => {
    tokenStore.set(null)
    setUser(null)
    setStatus('anonymous')
    qc.clear()
  }, [qc])

  // On reload the in-memory token is gone: the HttpOnly refresh cookie restores the session silently.
  useEffect(() => {
    setSessionExpiredHandler(clear)
    refreshSession()
      .then((r) => { setUser(r.user); setStatus('authenticated') })
      .catch(() => setStatus('anonymous'))
  }, [clear])

  const accept = useCallback((r: AuthResponse) => {
    tokenStore.set(r.accessToken)
    setUser(r.user)
    setStatus('authenticated')
    return r.user
  }, [])

  const value = useMemo<AuthState>(() => ({
    user,
    status,
    login: async (email, password) => accept((await api.post<AuthResponse>('/auth/login', { email, password })).data),
    register: async (data) => accept((await api.post<AuthResponse>('/auth/register', data)).data),
    logout: async () => {
      try { await api.post('/auth/logout') } finally { clear() }
    },
    setUser,
  }), [user, status, accept, clear])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>')
  return ctx
}

export function homeFor(role: User['role']): string {
  return role === 'ADMIN' ? '/admin' : role === 'TEACHER' ? '/teacher' : '/dashboard'
}
