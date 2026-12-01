import { useQuery } from '@tanstack/react-query'
import { api } from './http'

/** Máy chủ đã cấu hình AI chưa; chưa thì giao diện không hiện nút AI. */
export function useAiAvailable() {
  const status = useQuery({
    queryKey: ['ai-status'],
    queryFn: () => api<{ available: boolean }>('/ai/status'),
    staleTime: Infinity,
  })
  return status.data?.available ?? false
}
