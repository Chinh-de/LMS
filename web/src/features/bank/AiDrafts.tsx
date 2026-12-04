import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Select, Textarea, TextField } from '@/shared/ui/form'
import { Panel } from '@/shared/ui/layout'
import { ErrorNote } from '@/shared/ui/states'
import { DIFFICULTY, QUESTION_TYPE, type QuestionDraft } from './types'

export type SourceLesson = { id: string; title: string; markdown: string }

type Props = {
  courseId: string
  /** Bài đọc của khóa, để lấy nội dung làm tài liệu nguồn. */
  lessons: SourceLesson[]
  adding: boolean
  onAdd: (draft: QuestionDraft, onSaved: () => void) => void
}

export function AiDrafts({ courseId, lessons, adding, onAdd }: Props) {
  const [source, setSource] = useState('')
  const [drafts, setDrafts] = useState<QuestionDraft[]>([])
  const generate = useMutation({
    mutationFn: (body: unknown) => api<QuestionDraft[]>(`/courses/${courseId}/question-drafts`, { method: 'POST', body }),
    onSuccess: setDrafts,
  })

  return (
    <Panel title="Soạn câu hỏi nháp bằng AI">
      <p className="mb-3 text-muted-foreground">Đoạn tài liệu dưới đây được gửi tới dịch vụ AI bên ngoài. Câu nháp chỉ vào ngân hàng khi bạn bấm thêm.</p>
      <form
        className="grid gap-3 sm:grid-cols-3"
        onSubmit={onSubmit((data) => generate.mutate({
          topic: field(data, 'aiTopic'),
          difficulty: field(data, 'aiDifficulty'),
          count: Number(field(data, 'aiCount')),
          sourceText: source,
        }))}
      >
        <TextField label="Chủ đề của câu nháp" name="aiTopic" maxLength={100} required />
        <Field label="Độ khó của câu nháp">
          {(id) => (
            <Select id={id} name="aiDifficulty" defaultValue="EASY">
              {Object.entries(DIFFICULTY).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
            </Select>
          )}
        </Field>
        <TextField label="Số câu nháp" name="aiCount" type="number" min={1} max={10} defaultValue={3} required />
        {lessons.length > 0 && (
          <div className="sm:col-span-3">
            <Field label="Lấy nội dung từ bài đọc">
              {(id) => (
                <Select id={id} value="" onChange={(e) => setSource(lessons.find((l) => l.id === e.target.value)?.markdown ?? source)}>
                  <option value="">Chọn bài</option>
                  {lessons.map((l) => <option key={l.id} value={l.id}>{l.title}</option>)}
                </Select>
              )}
            </Field>
          </div>
        )}
        <div className="sm:col-span-3">
          <Field label="Tài liệu nguồn">
            {(id) => <Textarea id={id} value={source} onChange={(e) => setSource(e.target.value)} maxLength={20000} required />}
          </Field>
        </div>
        <div className="space-y-2 sm:col-span-3">
          <ErrorNote error={generate.error} />
          <Button type="submit" variant="outline" disabled={generate.isPending}>
            {generate.isPending ? 'AI đang soạn' : 'Soạn câu nháp'}
          </Button>
        </div>
      </form>
      {drafts.length > 0 && (
        <ul className="mt-4 space-y-3" aria-label="Câu nháp">
          {drafts.map((draft, index) => (
            <li key={`${index}-${draft.text}`} className="rounded-md border border-border p-3">
              <p className="font-bold break-words">{draft.text}</p>
              <p className="text-sm text-muted-foreground">{QUESTION_TYPE[draft.type]}, nội dung do AI tạo, hãy kiểm tra đáp án</p>
              <ul className="my-2 list-disc pl-5">
                {draft.options.map((option, position) => (
                  <li key={position}>{option.text}{option.correct && <strong className="text-link"> (đúng)</strong>}</li>
                ))}
                {draft.acceptedAnswers.map((answer) => <li key={answer}>{answer}<strong className="text-link"> (chấp nhận)</strong></li>)}
              </ul>
              <div className="flex gap-2">
                <Button size="sm" disabled={adding} onClick={() => onAdd(draft, () => setDrafts((all) => all.filter((d) => d !== draft)))}>
                  Thêm vào ngân hàng
                </Button>
                <Button size="sm" variant="ghost" onClick={() => setDrafts((all) => all.filter((d) => d !== draft))}>Bỏ</Button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </Panel>
  )
}
