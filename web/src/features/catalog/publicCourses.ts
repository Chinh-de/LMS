import { useQuery } from '@tanstack/react-query'
import { api } from '@/shared/api/http'
import type { Category, CourseCardData, Page } from '@/shared/api/types'

// Xếp theo số để "Lớp 2" đứng trước "Lớp 10"
const byName = (a: Category, b: Category) => a.name.localeCompare(b.name, 'vi', { numeric: true })

export const useCategories = () =>
  useQuery({ queryKey: ['categories'], queryFn: () => api<Category[]>('/categories'), select: (list) => [...list].sort(byName) })

export const useSubjects = () => useQuery({ queryKey: ['subjects'], queryFn: () => api<string[]>('/courses/subjects') })

export const usePublicCourses = (page: number, size: number, text = '', categoryId = '', subject = '') =>
  useQuery({
    queryKey: ['catalog', text, categoryId, subject, page, size],
    queryFn: () => {
      const query = new URLSearchParams({ page: String(page), size: String(size), q: text })
      if (categoryId) query.set('categoryId', categoryId)
      if (subject) query.set('subject', subject)
      return api<Page<CourseCardData>>(`/courses?${query}`)
    },
  })
