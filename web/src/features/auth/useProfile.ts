import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useEffect, useSyncExternalStore } from 'react'
import { api } from '@/shared/api/http'
import type { Profile } from '@/shared/api/types'
import { session } from '@/shared/lib/session'

/** Phiên hiện tại: token và hồ sơ người dùng. */
export function useProfile() {
  const token = useSyncExternalStore(session.subscribe, session.token)
  const client = useQueryClient()
  // Đăng xuất hoặc hết phiên: xóa dữ liệu đã tải của người trước
  useEffect(() => {
    if (!token) client.clear()
  }, [token, client])
  const query = useQuery({
    queryKey: ['me', token],
    queryFn: () => api<Profile>('/auth/me'),
    enabled: !!token,
    staleTime: Infinity,
  })
  return { token, profile: query.data, query }
}
