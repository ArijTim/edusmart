import { useMutation, useQueryClient, type QueryKey } from '@tanstack/react-query'
import { toast } from 'sonner'
import { errorMessage } from '@/lib/api'

/** Mutation helper: invalidates the given keys and toasts success / the server's error message. */
export function useApiMutation<TVars, TData = unknown>(
  fn: (v: TVars) => Promise<TData>,
  opts: { invalidate?: QueryKey[]; success?: string | ((d: TData) => string); onSuccess?: (d: TData, v: TVars) => void } = {},
) {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: fn,
    onSuccess: (data, vars) => {
      opts.invalidate?.forEach((k) => qc.invalidateQueries({ queryKey: k }))
      if (opts.success) toast.success(typeof opts.success === 'function' ? opts.success(data) : opts.success)
      opts.onSuccess?.(data, vars)
    },
    onError: (e) => toast.error(errorMessage(e)),
  })
}
