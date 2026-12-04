import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import { courseTreeQuery, useStaffCourses } from '@/shared/api/staff'
import type { Page } from '@/shared/api/types'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Select, Textarea } from '@/shared/ui/form'
import { Pager, Panel } from '@/shared/ui/layout'
import { type Post, PostBody } from '@/shared/ui/post'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'

type Item = { courseId: string; lessonId: string; question: Post }

export function QuestionInbox() {
  const client = useQueryClient()
  const courses = useStaffCourses()
  const [filter, setFilter] = useState({ courseId: '', lessonId: '', unanswered: true, page: 0 })
  const change = (next: Partial<typeof filter>) => setFilter({ ...filter, page: 0, ...next })
  const params = new URLSearchParams({ page: String(filter.page), size: '10', unanswered: String(filter.unanswered) })
  if (filter.courseId) params.set('courseId', filter.courseId)
  if (filter.lessonId) params.set('lessonId', filter.lessonId)
  const inbox = useQuery({ queryKey: ['question-inbox', params.toString()], queryFn: () => api<Page<Item>>(`/teaching/questions?${params}`) })
  const mine = courses.data?.items ?? []
  // Mục lục của các khóa đang hiện, để gọi tên bài và lọc theo bài
  const wanted = [...new Set([filter.courseId, ...(inbox.data?.items.map((i) => i.courseId) ?? [])].filter(Boolean))]
  const trees = useQueries({ queries: wanted.map(courseTreeQuery) })
  const lessonsOf = (courseId: string) => trees[wanted.indexOf(courseId)]?.data?.sections.flatMap((s) => s.lessons) ?? []
  const reply = useMutation({
    mutationFn: (input: { item: Item; body: string }) =>
      api(`/courses/${input.item.courseId}/lessons/${input.item.lessonId}/questions-and-answers`, {
        method: 'POST', body: { body: input.body, parentId: input.item.question.id },
      }),
    onSuccess: () => client.invalidateQueries({ queryKey: ['question-inbox'] }),
  })

  return (
    <div className="space-y-4">
      <Panel>
        <div className="grid gap-3 sm:grid-cols-3">
          <Field label="Khóa học">{(id) => (
            <Select id={id} value={filter.courseId} onChange={(e) => change({ courseId: e.target.value, lessonId: '' })}>
              <option value="">Tất cả khóa</option>
              {mine.map((c) => <option key={c.id} value={c.id}>{c.title}</option>)}
            </Select>
          )}</Field>
          <Field label="Bài học">{(id) => (
            <Select id={id} value={filter.lessonId} disabled={!filter.courseId} onChange={(e) => change({ lessonId: e.target.value })}>
              <option value="">{filter.courseId ? 'Tất cả bài' : 'Chọn khóa trước'}</option>
              {filter.courseId && lessonsOf(filter.courseId).map((l) => <option key={l.id} value={l.id}>{l.title}</option>)}
            </Select>
          )}</Field>
          <Field label="Trạng thái">{(id) => (
            <Select id={id} value={String(filter.unanswered)} onChange={(e) => change({ unanswered: e.target.value === 'true' })}>
              <option value="true">Chưa trả lời</option>
              <option value="false">Tất cả</option>
            </Select>
          )}</Field>
        </div>
      </Panel>
      <ErrorNote error={reply.error} />
      <QueryView query={inbox} isEmpty={(d) => d.total === 0} empty={<Empty title="Không có câu hỏi nào khớp bộ lọc" />}>
        {(data) => (
          <>
            <ul className="space-y-4">
              {data.items.map((item) => (
                <li key={item.question.id} className="surface space-y-3 p-4">
                  <p className="font-bold">
                    {mine.find((c) => c.id === item.courseId)?.title ?? 'Khóa học'}, {lessonsOf(item.courseId).find((l) => l.id === item.lessonId)?.title ?? 'bài học'}
                  </p>
                  <div><PostBody post={item.question} /></div>
                  {item.question.replies.length > 0 && (
                    <ul className="space-y-3 border-l-2 border-border pl-4">
                      {item.question.replies.map((r) => <li key={r.id}><PostBody post={r} /></li>)}
                    </ul>
                  )}
                  <form className="space-y-2" onSubmit={onSubmit((form, element) => reply.mutate({ item, body: field(form, 'body') }, { onSuccess: () => element.reset() }))}>
                    <Textarea name="body" aria-label="Câu trả lời của bạn" placeholder="Câu trả lời của bạn, viết được Markdown" required maxLength={4000} className="min-h-16" />
                    <Button type="submit" variant="outline" size="sm" disabled={reply.isPending}>Trả lời</Button>
                  </form>
                </li>
              ))}
            </ul>
            <Pager page={data.page} size={data.size} total={data.total} onPage={(page) => setFilter({ ...filter, page })} />
          </>
        )}
      </QueryView>
    </div>
  )
}
