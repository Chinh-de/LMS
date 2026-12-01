import { useQuery } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import type { Category, CourseCardData, Page } from '@/shared/api/types'

export const useCategories = () =>
  useQuery({ queryKey: ['categories'], queryFn: () => api<Category[]>('/categories') })

export const usePublicCourses = (page: number, size: number, text = '', categoryId = '') =>
  useQuery({
    queryKey: ['catalog', text, categoryId, page, size],
    queryFn: () => {
      const query = new URLSearchParams({ page: String(page), size: String(size), q: text })
      if (categoryId) query.set('categoryId', categoryId)
      return api<Page<CourseCardData>>(`/courses?${query}`)
    },
  })
