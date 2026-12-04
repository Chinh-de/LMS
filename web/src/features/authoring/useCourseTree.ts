import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import type { CourseTree } from '@/shared/api/types'

export const useCourseTree = (courseId: string) =>
  useQuery({ queryKey: ['course', courseId], queryFn: () => api<CourseTree>(`/courses/${courseId}`) })

type Change = { path: string; method: 'POST' | 'PUT' | 'DELETE'; body?: unknown }

/** Mọi thay đổi trên một khóa: gọi API rồi đọc lại cây khóa. Đường dẫn tính từ khóa đó. */
export function useCourseChange(courseId: string) {
  const client = useQueryClient()
  return useMutation({
    mutationFn: ({ path, method, body }: Change) => api<unknown>(`/courses/${courseId}${path}`, { method, body }),
    onSuccess: () => client.invalidateQueries({ queryKey: ['course', courseId] }),
  })
}

export function moved(ids: string[], index: number, delta: number): string[] {
  const result = [...ids]
  const [item] = result.splice(index, 1)
  result.splice(index + delta, 0, item)
  return result
}
