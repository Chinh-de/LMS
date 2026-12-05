import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import { Button } from '@/shared/ui/button'
import { Panel } from '@/shared/ui/layout'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'
import { GrantAttempts } from './GrantAttempts'
import { QuizForm, type QuizDraft, type TopicCount } from './QuizForm'
import { QuizResults } from './QuizResults'

type Quiz = QuizDraft & { id: string }

export function QuizBuilder({ courseId }: { courseId: string }) {
  const client = useQueryClient()
  const [editing, setEditing] = useState<string | null>(null)
  // Đổi key để form tạo mới trở về trống sau khi tạo xong
  const [createKey, setCreateKey] = useState(0)
  const key = ['quizzes', courseId]
  const list = useQuery({ queryKey: key, queryFn: () => api<Quiz[]>(`/courses/${courseId}/quizzes`) })
  const topics = useQuery({ queryKey: ['question-topics', courseId], queryFn: () => api<TopicCount[]>(`/courses/${courseId}/questions/topics`) })
  const save = useMutation({
    mutationFn: ({ id, draft }: { id?: string; draft: QuizDraft }) =>
      api(id ? `/courses/${courseId}/quizzes/${id}` : `/courses/${courseId}/quizzes`, { method: id ? 'PUT' : 'POST', body: draft }),
    onSuccess: (_result, input) => {
      if (!input.id) setCreateKey((k) => k + 1)
      setEditing(null)
      return client.invalidateQueries({ queryKey: key })
    },
  })
  const creating = save.variables && !save.variables.id
  const remove = useMutation({
    mutationFn: (id: string) => api(`/courses/${courseId}/quizzes/${id}`, { method: 'DELETE' }),
    onSuccess: () => client.invalidateQueries({ queryKey: key }),
  })

  return (
    <div className="space-y-4">
      <Panel title="Tạo bài kiểm tra">
        <QuizForm key={createKey} topics={topics.data ?? []} submitLabel="Tạo bài kiểm tra" pending={save.isPending} error={creating ? save.error : null}
          onSave={(draft) => save.mutate({ draft })} />
      </Panel>
      <QueryView query={list} isEmpty={(d) => d.length === 0} empty={<Empty title="Chưa có bài kiểm tra">Thêm câu hỏi vào ngân hàng, tạo bài kiểm tra, rồi gắn vào một bài học.</Empty>}>
        {(items) => (
          <>
          <ErrorNote error={remove.error} />
          <ul className="surface divide-y divide-border">
            {items.map((quiz) => (
              <li key={quiz.id} className="px-4 py-3">
                {editing === quiz.id ? (
                  <QuizForm initial={quiz} topics={topics.data ?? []} submitLabel="Lưu thay đổi" pending={save.isPending} error={save.error}
                    onSave={(draft) => save.mutate({ id: quiz.id, draft })} onCancel={() => setEditing(null)} />
                ) : (
                  <>
                    <div className="flex flex-wrap items-start gap-2">
                      <div className="min-w-0 flex-1">
                        <p className="font-bold">{quiz.title}</p>
                        <p className="text-sm text-muted-foreground">
                          {quiz.matrix.reduce((sum, r) => sum + r.count, 0)} câu, {quiz.durationMinutes} phút, {quiz.maxAttempts} lượt, đạt từ {quiz.passPercent}%
                        </p>
                      </div>
                      <Button variant="outline" size="sm" onClick={() => { save.reset(); setEditing(quiz.id) }}>Sửa</Button>
                      <Button variant="ghost" size="sm" disabled={remove.isPending}
                        onClick={() => window.confirm(`Xóa bài kiểm tra "${quiz.title}"?`) && remove.mutate(quiz.id)}>Xóa</Button>
                    </div>
                    <GrantAttempts courseId={courseId} quizId={quiz.id} />
                    <QuizResults courseId={courseId} quizId={quiz.id} maxAttempts={quiz.maxAttempts} />
                  </>
                )}
              </li>
            ))}
          </ul>
          </>
        )}
      </QueryView>
    </div>
  )
}
