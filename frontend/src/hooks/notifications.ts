import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '@/lib/api'
import type { Notification, Page } from '@/types/api'

export function useUnreadCount() {
  return useQuery({
    queryKey: ['notifications', 'unread-count'],
    queryFn: () => api.get<{ count: number }>('/notifications/unread-count').then((r) => r.data.count ?? 0),
    refetchInterval: 30_000,   // polling: notifications are not time-critical
  })
}

export function useNotifications(unreadOnly = false, page = 0, size = 20) {
  return useQuery({
    queryKey: ['notifications', 'list', unreadOnly, page, size],
    queryFn: () => api.get<Page<Notification>>('/notifications', { params: { unreadOnly, page, size } }).then((r) => r.data),
  })
}

export function useMarkRead() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => api.patch(`/notifications/${id}/read`),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['notifications'] }),
  })
}

export function useMarkAllRead() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: () => api.post('/notifications/read-all'),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['notifications'] }),
  })
}
