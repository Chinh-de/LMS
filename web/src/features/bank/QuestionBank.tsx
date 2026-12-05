import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useAiAvailable } from '@/shared/api/ai'
import { api } from '@/shared/api/http'
import type { Page } from '@/shared/api/types'
import { Button } from '@/shared/ui/button'
import { Pager, Panel } from '@/shared/ui/layout'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'
import { AiDrafts, type SourceDocument, type SourceLesson } from './AiDrafts'
import { QuestionForm } from './QuestionForm'
import { DIFFICULTY, QUESTION_TYPE, type BankQuestion, type QuestionDraft } from './types'

type Props = { courseId: string; lessons: SourceLesson[]; documents: SourceDocument[] }

export function QuestionBank({ courseId, lessons, documents }: Props) {
  const ai = useAiAvailable()
  const client = useQueryClient()
  const [page, setPage] = useState(0)
  const [editing, setEditing] = useState<string | 'new' | null>(null)
  const base = `/courses/${courseId}/questions`
  const key = ['questions', courseId]
  const list = useQuery({ queryKey: [...key, page], queryFn: () => api<Page<BankQuestion>>(`${base}?page=${page}&size=15`) })
  const change = useMutation({
    mutationFn: (request: { id?: string; method: 'POST' | 'PUT' | 'DELETE'; body?: QuestionDraft }) =>
      api(request.id ? `${base}/${request.id}` : base, { method: request.method, body: request.body }),
    onSuccess: () => {
      setEditing(null)
      void client.invalidateQueries({ queryKey: ['question-topics', courseId] })
      return client.invalidateQueries({ queryKey: key })
    },
  })

  return (
    <div className="space-y-4">
    {ai && (
      <AiDrafts
        courseId={courseId}
        lessons={lessons}
        documents={documents}
        adding={change.isPending}
        onAdd={(body, onSaved) => change.mutate({ method: 'POST', body }, { onSuccess: onSaved })}
      />
    )}
    <Panel title="Ngân hàng câu hỏi" actions={<Button variant="outline" onClick={() => setEditing('new')}>Thêm câu hỏi</Button>}>
      <ErrorNote error={change.error} />
      {editing === 'new' && <QuestionForm pending={change.isPending} onCancel={() => setEditing(null)} onSave={(body) => change.mutate({ method: 'POST', body })} />}
      <QueryView query={list} isEmpty={(d) => d.total === 0} empty={<Empty title="Chưa có câu hỏi" />}>
        {(data) => (
          <>
            <ul className="divide-y divide-border">
              {data.items.map((q) => (
                <li key={q.id} className="py-3">
                  {editing === q.id ? (
                    <QuestionForm initial={q} pending={change.isPending} onCancel={() => setEditing(null)} onSave={(body) => change.mutate({ id: q.id, method: 'PUT', body })} />
                  ) : (
                    <div className="flex flex-wrap items-start gap-2">
                      <div className="min-w-0 flex-1">
                        <p className="break-words">{q.text}</p>
                        <p className="text-sm text-muted-foreground">{q.topic}, {DIFFICULTY[q.difficulty]}, {QUESTION_TYPE[q.type]}</p>
                      </div>
                      <Button variant="outline" size="sm" onClick={() => setEditing(q.id)}>Sửa</Button>
                      <Button variant="ghost" size="sm" onClick={() => window.confirm('Xóa câu hỏi này?') && change.mutate({ id: q.id, method: 'DELETE' })}>Xóa</Button>
                    </div>
                  )}
                </li>
              ))}
            </ul>
            <Pager page={data.page} size={data.size} total={data.total} onPage={setPage} />
          </>
        )}
      </QueryView>
    </Panel>
    </div>
  )
}
