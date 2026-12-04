import { useState } from 'react'
import type { Difficulty, QuestionType } from '@/shared/api/types'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Select, Textarea, TextField } from '@/shared/ui/form'
import { Input } from '@/shared/ui/input'
import { DIFFICULTY, QUESTION_TYPE, type QuestionDraft } from './types'

const TRUE_FALSE = [{ text: 'Đúng', correct: true }, { text: 'Sai', correct: false }]
const BLANK = [{ text: '', correct: true }, { text: '', correct: false }]

type Props = { initial?: QuestionDraft; pending: boolean; onSave: (draft: QuestionDraft) => void; onCancel: () => void }

export function QuestionForm({ initial, pending, onSave, onCancel }: Props) {
  const [draft, setDraft] = useState<QuestionDraft>(
    initial ?? { topic: '', difficulty: 'EASY', type: 'SINGLE_CHOICE', text: '', options: BLANK, acceptedAnswers: [] },
  )
  const set = (values: Partial<QuestionDraft>) => setDraft((d) => ({ ...d, ...values }))
  const single = draft.type !== 'MULTIPLE_CHOICE'
  const short = draft.type === 'SHORT_ANSWER'

  function changeType(type: QuestionType) {
    set({ type, options: type === 'SHORT_ANSWER' ? [] : type === 'TRUE_FALSE' ? TRUE_FALSE : BLANK, acceptedAnswers: [] })
  }

  return (
    <form
      className="my-3 space-y-3 rounded-md border border-border bg-muted p-4"
      onSubmit={onSubmit(() => onSave({
        ...draft,
        options: draft.options.filter((o) => o.text.trim()),
        acceptedAnswers: draft.acceptedAnswers.filter((a) => a.trim()),
      }))}
    >
      <div className="grid gap-3 sm:grid-cols-3">
        <TextField label="Chủ đề" value={draft.topic} onChange={(e) => set({ topic: e.target.value })} maxLength={100} required />
        <Field label="Độ khó">{(id) => (
          <Select id={id} value={draft.difficulty} onChange={(e) => set({ difficulty: e.target.value as Difficulty })}>
            {Object.entries(DIFFICULTY).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </Select>
        )}</Field>
        <Field label="Loại câu">{(id) => (
          <Select id={id} value={draft.type} onChange={(e) => changeType(e.target.value as QuestionType)}>
            {Object.entries(QUESTION_TYPE).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </Select>
        )}</Field>
      </div>
      <Field label="Nội dung câu hỏi">{(id) => <Textarea id={id} className="min-h-20" value={draft.text} onChange={(e) => set({ text: e.target.value })} required />}</Field>
      {short ? (
        <Field label="Đáp án chấp nhận, mỗi dòng một đáp án">{(id) => (
          <Textarea id={id} className="min-h-20" value={draft.acceptedAnswers.join('\n')} onChange={(e) => set({ acceptedAnswers: e.target.value.split('\n') })} required />
        )}</Field>
      ) : (
        <fieldset className="space-y-2">
          <legend className="mb-1 font-bold">Lựa chọn (đánh dấu đáp án đúng)</legend>
          {draft.options.map((option, i) => (
            <div key={i} className="flex items-center gap-3">
              <input type={single ? 'radio' : 'checkbox'} name="correct" aria-label={`Lựa chọn ${i + 1} đúng`} className="size-5 shrink-0" checked={option.correct}
                onChange={(e) => set({ options: draft.options.map((o, j) => ({ ...o, correct: single ? j === i : j === i ? e.target.checked : o.correct })) })} />
              <Input aria-label={`Nội dung lựa chọn ${i + 1}`} value={option.text} readOnly={draft.type === 'TRUE_FALSE'}
                onChange={(e) => set({ options: draft.options.map((o, j) => (j === i ? { ...o, text: e.target.value } : o)) })} />
            </div>
          ))}
          {draft.type !== 'TRUE_FALSE' && draft.options.length < 10 && (
            <Button type="button" variant="ghost" size="sm" onClick={() => set({ options: [...draft.options, { text: '', correct: false }] })}>Thêm lựa chọn</Button>
          )}
        </fieldset>
      )}
      <div className="flex gap-2">
        <Button type="submit" disabled={pending}>Lưu câu hỏi</Button>
        <Button type="button" variant="ghost" onClick={onCancel}>Hủy</Button>
      </div>
    </form>
  )
}
