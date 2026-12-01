import { useQuery } from '@tanstack/react-query'
import { useSyncExternalStore } from 'react'
import { api } from '@/shared/api/http'
import type { Profile } from '@/shared/api/types'
import { session } from '@/shared/lib/session'

/** Phiên hiện tại: token và hồ sơ người dùng. */
export function useProfile() {
  const token = useSyncExternalStore(session.subscribe, session.token)
  const query = useQuery({
    queryKey: ['me', token],
    queryFn: () => api<Profile>('/auth/me'),
    enabled: !!token,
    staleTime: Infinity,
  })
  return { token, profile: query.data, query }
}
