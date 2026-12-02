import { useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { api } from '@/shared/api/http'
import { useStaffCourses } from '@/shared/api/staff'
import type { Assignment, Page } from '@/shared/api/types'
import { Field, Select } from '@/shared/ui/form'
import { Pager, Panel } from '@/shared/ui/layout'
import { Empty, QueryView } from '@/shared/ui/states'
import { SubmissionCard, type Submission } from './SubmissionCard'

type Item = Submission & { courseId: string; assignmentId: string; assignmentTitle: string; maxScore: number }

export function GradingInbox() {
  const client = useQueryClient()
  const courses = useStaffCourses()
  const [filter, setFilter] = useState({ courseId: '', assignmentId: '', graded: 'false', page: 0 })
  const change = (next: Partial<typeof filter>) => setFilter({ ...filter, page: 0, ...next })
  const assignments = useQuery({
    queryKey: ['assignments', filter.courseId],
    queryFn: () => api<Assignment[]>(`/courses/${filter.courseId}/assignments`),
    enabled: filter.courseId !== '',
  })
  const params = new URLSearchParams({ page: String(filter.page), size: '10' })
  for (const key of ['courseId', 'assignmentId', 'graded'] as const) if (filter[key]) params.set(key, filter[key])
  const inbox = useQuery({ queryKey: ['grading-inbox', params.toString()], queryFn: () => api<Page<Item>>(`/teaching/submissions?${params}`) })
  const mine = courses.data?.items ?? []

  return (
    <div className="space-y-4">
      <Panel>
        <div className="grid gap-3 sm:grid-cols-3">
          <Field label="Khóa học">{(id) => (
            <Select id={id} value={filter.courseId} onChange={(e) => change({ courseId: e.target.value, assignmentId: '' })}>
              <option value="">Tất cả khóa</option>
              {mine.map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
            </Select>
          )}</Field>
          <Field label="Bài tập">{(id) => (
            <Select id={id} value={filter.assignmentId} disabled={!filter.courseId} onChange={(e) => change({ assignmentId: e.target.value })}>
              <option value="">{filter.courseId ? 'Tất cả bài tập' : 'Chọn khóa trước'}</option>
              {(assignments.data ?? []).map((a) => <option key={a.id} value={a.id}>{a.title}</option>)}
            </Select>
          )}</Field>
          <Field label="Trạng thái">{(id) => (
            <Select id={id} value={filter.graded} onChange={(e) => change({ graded: e.target.value })}>
              <option value="false">Chưa chấm</option>
              <option value="true">Đã chấm</option>
              <option value="">Tất cả</option>
            </Select>
          )}</Field>
        </div>
      </Panel>
      <QueryView query={inbox} isEmpty={(d) => d.total === 0} empty={<Empty title="Không có bài nộp nào khớp bộ lọc" />}>
        {(data) => (
          <Panel title={`${data.total} bài nộp`}>
            <ul className="space-y-3">
              {data.items.map((item) => (
                <SubmissionCard
                  key={item.id} item={item} assignmentId={item.assignmentId} maxScore={item.maxScore} canExtend={false}
                  onChanged={() => client.invalidateQueries({ queryKey: ['grading-inbox'] })}
                  heading={<p><Link to={`/teach/${item.courseId}?tab=assignments`} className="text-link underline">{mine.find((c) => c.id === item.courseId)?.title ?? 'Khóa học'}</Link>, {item.assignmentTitle}</p>}
                />
              ))}
            </ul>
            <Pager page={data.page} size={data.size} total={data.total} onPage={(page) => setFilter({ ...filter, page })} />
          </Panel>
        )}
      </QueryView>
    </div>
  )
}
