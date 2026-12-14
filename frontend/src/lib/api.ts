import axios, { AxiosError, type AxiosRequestConfig } from 'axios'
import type { ApiErrorBody, AuthResponse } from '@/types/api'

/**
 * Single Axios instance. The access token lives only in memory (never localStorage: XSS could read it);
 * the refresh token is an HttpOnly cookie the browser sends to /api/auth/* by itself.
 */
let accessToken: string | null = null
let onSessionExpired: (() => void) | null = null

export const tokenStore = {
  get: () => accessToken,
  set: (t: string | null) => { accessToken = t },
}

export function setSessionExpiredHandler(fn: () => void) {
  onSessionExpired = fn
}

export const api = axios.create({ baseURL: '/api', withCredentials: true })

api.interceptors.request.use((config) => {
  if (accessToken) config.headers.set('Authorization', `Bearer ${accessToken}`)
  return config
})

// Single-flight refresh: concurrent 401s wait for the same promise instead of rotating the token N times.
let refreshing: Promise<AuthResponse> | null = null

export function refreshSession(): Promise<AuthResponse> {
  refreshing ??= axios
    .post<AuthResponse>('/api/auth/refresh', null, { withCredentials: true })
    .then((r) => {
      accessToken = r.data.accessToken
      return r.data
    })
    .finally(() => { refreshing = null })
  return refreshing
}

type RetriableConfig = AxiosRequestConfig & { _retried?: boolean }

api.interceptors.response.use(
  (r) => r,
  async (error: AxiosError) => {
    const config = error.config as RetriableConfig | undefined
    const url = config?.url ?? ''
    if (error.response?.status === 401 && config && !config._retried && !url.startsWith('/auth/')) {
      config._retried = true
      try {
        await refreshSession()
        return api(config)
      } catch {
        accessToken = null
        onSessionExpired?.()
      }
    }
    return Promise.reject(error)
  },
)

/** Human-readable message from any API error. */
export function errorMessage(error: unknown, fallback = 'Something went wrong. Please try again.'): string {
  if (axios.isAxiosError(error)) {
    const body = error.response?.data as ApiErrorBody | undefined
    if (body?.fieldErrors?.length) return body.fieldErrors.map((f) => f.message).join(' · ')
    if (body?.message) return body.message
    if (!error.response) return 'The server cannot be reached. Check your connection.'
  }
  return fallback
}

/** Server-side validation errors keyed by field name, for inline display. */
export function fieldErrors(error: unknown): Record<string, string> {
  if (!axios.isAxiosError(error)) return {}
  const body = error.response?.data as ApiErrorBody | undefined
  return Object.fromEntries((body?.fieldErrors ?? []).map((f) => [f.field, f.message]))
}

export function statusOf(error: unknown): number | undefined {
  return axios.isAxiosError(error) ? error.response?.status : undefined
}
