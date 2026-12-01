import { useQuery } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import type { Page } from '@/shared/api/types'

/** Khóa học viên đang đăng ký. Chỉ gọi khi người xem là học viên. */
export function useEnrolledIds(enabled: boolean) {
  const mine = useQuery({
    queryKey: ['enrollments', 'ids'],
    // shortcut: chỉ lấy 100 khóa đầu; khóa ngoài số đó vẫn được server báo "đã đăng ký" khi bấm
    queryFn: () => api<Page<{ courseId: string }>>('/enrollments?page=0&size=100'),
    enabled,
  })
  return new Set(mine.data?.items.map((item) => item.courseId))
}
