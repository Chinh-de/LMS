import { useQuery } from '@tanstack/react-query'
import { api } from './http'
import type { CourseTree, ManagedCourse, Page } from './types'

export function useStaffCourses() {
  return useQuery({ queryKey: ['teaching', 'all'], queryFn: () => api<Page<ManagedCourse>>('/courses/mine?page=0&size=100') })
}

export const courseTreeQuery = (courseId: string) => ({
  queryKey: ['course', courseId],
  queryFn: () => api<CourseTree>(`/courses/${courseId}`),
})
