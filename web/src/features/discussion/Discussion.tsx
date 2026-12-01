import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import type { Page } from '@/shared/api/types'
import { field, formatDateTime } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { onSubmit, Textarea } from '@/shared/ui/form'
import { Pager } from '@/shared/ui/layout'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'

type Post = {
  id: string
  authorId: string
  authorName: string
  fromStaff: boolean
  body: string
  createdAt: string
  deleted: boolean
  replies: Post[]
}

type Props = { courseId: string; lessonId: string; userId: string; prompt?: string }

export function Discussion({ courseId, lessonId, userId, prompt = 'Đặt câu hỏi về bài này' }: Props) {
  const [page, setPage] = useState(0)
  const client = useQueryClient()
  const key = ['discussion', courseId, lessonId]
  const base = `/courses/${courseId}/lessons/${lessonId}/questions-and-answers`
  const posts = useQuery({ queryKey: [...key, page], queryFn: () => api<Page<Post>>(`${base}?page=${page}&size=10`) })
  const refresh = () => client.invalidateQueries({ queryKey: key })
  const write = useMutation({
    mutationFn: (input: { body: string; parentId?: string; form: HTMLFormElement }) =>
      api(base, { method: 'POST', body: { body: input.body, parentId: input.parentId } }),
    onSuccess: (_data, input) => {
      input.form.reset()
      return refresh()
    },
  })
  const remove = useMutation({
    mutationFn: (id: string) => api(`/courses/${courseId}/questions-and-answers/${id}`, { method: 'DELETE' }),
    onSuccess: refresh,
  })

  const composer = (label: string, parentId?: string) => (
    <form
      className="space-y-2"
      onSubmit={onSubmit((data, form) => write.mutate({ body: field(data, 'body'), parentId, form }))}
    >
      <Textarea name="body" aria-label={label} placeholder={label} required maxLength={4000} className="min-h-16" />
      <Button type="submit" variant="outline" size="sm" disabled={write.isPending}>
        Gửi
      </Button>
    </form>
  )
  const entry = (post: Post) => (
    <div>
      <p className="text-sm text-muted-foreground">
        <strong className="text-foreground">{post.authorName}</strong>
        {post.fromStaff && ' (giảng dạy)'}, {formatDateTime(post.createdAt)}
      </p>
      <p className="break-words whitespace-pre-wrap">{post.deleted ? <em>Nội dung đã được xóa.</em> : post.body}</p>
      {!post.deleted && post.authorId === userId && (
        <Button variant="link" size="sm" className="px-0" onClick={() => window.confirm('Xóa nội dung này?') && remove.mutate(post.id)}>
          Xóa
        </Button>
      )}
    </div>
  )

  return (
    <section aria-label="Hỏi đáp" className="space-y-4 border-t border-border pt-6">
      <h2 className="text-xl font-semibold">Hỏi đáp</h2>
      {composer(prompt)}
      <ErrorNote error={write.error ?? remove.error} />
      <QueryView query={posts} isEmpty={(d) => d.total === 0} empty={<Empty title="Chưa có câu hỏi nào" />}>
        {(data) => (
          <>
            <ul className="space-y-4">
              {data.items.map((question) => (
                <li key={question.id} className="rounded-md border border-border p-4">
                  {entry(question)}
                  <ul className="mt-3 space-y-3 border-l-2 border-border pl-4">
                    {question.replies.map((reply) => (
                      <li key={reply.id}>{entry(reply)}</li>
                    ))}
                  </ul>
                  {!question.deleted && (
                    <details className="mt-2">
                      <summary className="cursor-pointer py-2 text-link">Trả lời</summary>
                      {composer('Câu trả lời của bạn', question.id)}
                    </details>
                  )}
                </li>
              ))}
            </ul>
            <Pager page={data.page} size={data.size} total={data.total} onPage={setPage} />
          </>
        )}
      </QueryView>
    </section>
  )
}
