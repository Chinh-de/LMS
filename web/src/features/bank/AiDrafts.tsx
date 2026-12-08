import { useMutation, useQueries } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Select, Textarea, TextField } from '@/shared/ui/form'
import { Panel } from '@/shared/ui/layout'
import { ErrorNote } from '@/shared/ui/states'
import { DIFFICULTY, QUESTION_TYPE, type QuestionDraft } from './types'

export type SourceLesson = { id: string; title: string; markdown: string }
export type SourceDocument = { assetId: string; title: string }

/** Giới hạn của server cho tài liệu nguồn; chữ trong PDF được server đếm thêm. */
const MAX_SOURCE = 20_000
const MAX_DOCUMENTS = 5

type Props = {
  courseId: string
  /** Bài đọc của khóa, lấy nội dung làm tài liệu nguồn. */
  lessons: SourceLesson[]
  /** Tài liệu PDF của khóa; server đọc chữ trong file. */
  documents: SourceDocument[]
  adding: boolean
  onAdd: (draft: QuestionDraft, onSaved: () => void) => void
}

export function AiDrafts({ courseId, lessons, documents, adding, onAdd }: Props) {
  const [lessonIds, setLessonIds] = useState<string[]>([])
  const [assetIds, setAssetIds] = useState<string[]>([])
  const [extra, setExtra] = useState('')
  const [drafts, setDrafts] = useState<QuestionDraft[]>([])
  // Bài tài liệu nhận cả ảnh; chỉ giữ file thật sự là PDF vì server chỉ đọc được PDF
  const kinds = useQueries({
    queries: documents.map((d) => ({
      queryKey: ['asset', d.assetId],
      queryFn: () => api<{ contentType: string }>(`/media/${d.assetId}`),
    })),
  })
  const pdfs = documents.filter((_, i) => kinds[i]?.data?.contentType === 'application/pdf')
  const generate = useMutation({
    mutationFn: (body: unknown) => api<QuestionDraft[]>(`/courses/${courseId}/question-drafts`, { method: 'POST', body }),
    onSuccess: setDrafts,
  })
  const sourceText = [
    ...lessons.filter((l) => lessonIds.includes(l.id)).map((l) => `## ${l.title}\n${l.markdown}`),
    extra.trim(),
  ].filter(Boolean).join('\n\n')
  const tooLong = sourceText.length > MAX_SOURCE
  const empty = sourceText.length === 0 && assetIds.length === 0

  return (
    <Panel title="Soạn câu hỏi nháp bằng AI">
      <p className="mb-3 text-muted-foreground">Nội dung bài đọc và file được chọn sẽ được gửi tới dịch vụ AI bên ngoài. Câu nháp chỉ vào ngân hàng khi bạn bấm thêm.</p>
      <form
        className="grid gap-3 sm:grid-cols-3"
        onSubmit={onSubmit((data) => generate.mutate({
          topic: field(data, 'aiTopic'),
          difficulty: field(data, 'aiDifficulty'),
          count: Number(field(data, 'aiCount')),
          sourceText,
          assetIds,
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
        <SourcePicker legend="Bài đọc làm nguồn" items={lessons.map((l) => ({ id: l.id, label: l.title }))} selected={lessonIds} onChange={setLessonIds} />
        <SourcePicker legend={`Tài liệu PDF làm nguồn (tối đa ${MAX_DOCUMENTS})`} items={pdfs.map((d) => ({ id: d.assetId, label: d.title }))}
          selected={assetIds} onChange={setAssetIds} max={MAX_DOCUMENTS} />
        <div className="sm:col-span-3">
          <Field label="Đoạn văn thêm (tùy chọn)">
            {(id) => <Textarea id={id} value={extra} onChange={(e) => setExtra(e.target.value)} />}
          </Field>
          <p className={`mt-1 text-sm ${tooLong ? 'text-destructive' : 'text-muted-foreground'}`}>
            {sourceText.length.toLocaleString('vi-VN')} / {MAX_SOURCE.toLocaleString('vi-VN')} ký tự
            {tooLong && '. Bỏ bớt bài hoặc rút gọn đoạn văn.'}
          </p>
        </div>
        <div className="space-y-2 sm:col-span-3">
          <ErrorNote error={generate.error} />
          <Button type="submit" variant="outline" disabled={generate.isPending || tooLong || empty}>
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

type PickerProps = {
  legend: string
  items: { id: string; label: string }[]
  selected: string[]
  onChange: (ids: string[]) => void
  max?: number
}

function SourcePicker({ legend, items, selected, onChange, max = Infinity }: PickerProps) {
  if (items.length === 0) return null
  return (
    <fieldset className="space-y-1 sm:col-span-3">
      <legend className="mb-1 font-bold">{legend}</legend>
      {items.map((item) => {
        const checked = selected.includes(item.id)
        return (
          <label key={item.id} className="flex min-h-11 items-center gap-2">
            <input type="checkbox" className="size-5" checked={checked} disabled={!checked && selected.length >= max}
              onChange={() => onChange(checked ? selected.filter((id) => id !== item.id) : [...selected, item.id])} />
            <span className="break-words">{item.label}</span>
          </label>
        )
      })}
    </fieldset>
  )
}
