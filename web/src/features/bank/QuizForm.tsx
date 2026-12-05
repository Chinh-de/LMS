import { useId, useState } from 'react'
import type { Difficulty } from '@/shared/api/types'
import { field, fromLocalInput, toLocalInput } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Select, TextField } from '@/shared/ui/form'
import { Input } from '@/shared/ui/input'
import { ErrorNote } from '@/shared/ui/states'
import { DIFFICULTY } from './types'

export type MatrixRow = { topic: string; difficulty: Difficulty; count: number }
export type QuizDraft = {
  title: string
  matrix: MatrixRow[]
  durationMinutes: number
  maxAttempts: number
  passPercent: number
  scoringMode: 'ALL_OR_NOTHING' | 'PARTIAL'
  gradePolicy: 'HIGHEST' | 'LATEST' | 'AVERAGE'
  /** Để trống là không giới hạn. */
  opensAt: string | null
  closesAt: string | null
}

/** Số câu hiện có trong ngân hàng theo chủ đề và độ khó. */
export type TopicCount = { topic: string; difficulty: Difficulty; available: number }

const NEW_ROW: MatrixRow = { topic: '', difficulty: 'EASY', count: 1 }

type Props = {
  initial?: QuizDraft
  /** Chưa tải xong thì bỏ trống, form không chặn số câu. */
  topics?: TopicCount[]
  submitLabel: string
  pending: boolean
  error: unknown
  onSave: (draft: QuizDraft) => void
  onCancel?: () => void
}

/** Form tạo và sửa bài kiểm tra: thông số chung và ma trận đề. */
export function QuizForm({ initial, topics, submitLabel, pending, error, onSave, onCancel }: Props) {
  const available = (row: MatrixRow) =>
    topics?.find((t) => t.topic === row.topic.trim() && t.difficulty === row.difficulty)?.available ?? 0
  // Số câu trong ngân hàng chỉ để nhắc; server vẫn kiểm tra khi lưu
  const maxCount = (row: MatrixRow) => (available(row) > 0 ? available(row) : 100)
  const listId = useId()
  const [rows, setRows] = useState<MatrixRow[]>(initial?.matrix ?? [NEW_ROW])
  const setRow = (index: number, values: Partial<MatrixRow>) => setRows(rows.map((r, i) => (i === index ? { ...r, ...values } : r)))

  return (
    <form
      className="space-y-3"
      onSubmit={onSubmit((data) => {
        onSave({
          title: field(data, 'title'),
          matrix: rows,
          durationMinutes: Number(field(data, 'duration')),
          maxAttempts: Number(field(data, 'attempts')),
          passPercent: Number(field(data, 'pass')),
          scoringMode: field(data, 'scoring') as QuizDraft['scoringMode'],
          gradePolicy: field(data, 'policy') as QuizDraft['gradePolicy'],
          opensAt: fromLocalInput(field(data, 'opensAt')),
          closesAt: fromLocalInput(field(data, 'closesAt')),
        })
      })}
    >
      <TextField label="Tên bài kiểm tra" name="title" defaultValue={initial?.title} required />
      <div className="grid gap-3 sm:grid-cols-3">
        <TextField label="Thời gian (phút)" name="duration" type="number" min={1} max={600} defaultValue={initial?.durationMinutes ?? 15} required />
        <TextField label="Số lượt làm" name="attempts" type="number" min={1} max={20} defaultValue={initial?.maxAttempts ?? 2} required />
        <TextField label="Điểm đạt (%)" name="pass" type="number" min={0} max={100} defaultValue={initial?.passPercent ?? 50} required />
      </div>
      <div className="grid gap-3 sm:grid-cols-2">
        <TextField label="Mở từ (để trống là mở ngay)" name="opensAt" type="datetime-local" defaultValue={toLocalInput(initial?.opensAt ?? null)} />
        <TextField label="Đóng lúc (để trống là không đóng)" name="closesAt" type="datetime-local" defaultValue={toLocalInput(initial?.closesAt ?? null)} />
      </div>
      <div className="grid gap-3 sm:grid-cols-2">
        <Field label="Cách chấm">{(id) => (
          <Select id={id} name="scoring" defaultValue={initial?.scoringMode}>
            <option value="ALL_OR_NOTHING">Đúng hoàn toàn mới có điểm</option>
            <option value="PARTIAL">Chấm một phần cho câu nhiều đáp án</option>
          </Select>
        )}</Field>
        <Field label="Điểm của bài">{(id) => (
          <Select id={id} name="policy" defaultValue={initial?.gradePolicy}>
            <option value="HIGHEST">Lượt cao nhất</option>
            <option value="LATEST">Lượt gần nhất</option>
            <option value="AVERAGE">Trung bình các lượt</option>
          </Select>
        )}</Field>
      </div>
      <fieldset className="space-y-2">
        <legend className="mb-1 font-bold">Ma trận đề: chủ đề, độ khó, số câu</legend>
        <datalist id={listId}>
          {[...new Set((topics ?? []).map((t) => t.topic))].map((topic) => <option key={topic} value={topic} />)}
        </datalist>
        {rows.map((row, i) => (
          <div key={i} className="flex flex-wrap items-center gap-2">
            <Input aria-label="Chủ đề" placeholder="Chủ đề" list={listId} className="min-w-40 flex-1" value={row.topic} onChange={(e) => setRow(i, { topic: e.target.value })} required />
            <Select aria-label="Độ khó" className="w-auto" value={row.difficulty} onChange={(e) => setRow(i, { difficulty: e.target.value as Difficulty })}>
              {Object.entries(DIFFICULTY).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
            </Select>
            <Input aria-label="Số câu" type="number" min={1} max={maxCount(row)} className="w-20" value={row.count} onChange={(e) => setRow(i, { count: Number(e.target.value) })} required />
            {topics && <span className={`text-sm ${row.count > available(row) ? 'text-destructive' : 'text-muted-foreground'}`}>có {available(row)} câu</span>}
            {rows.length > 1 && <Button type="button" variant="ghost" size="sm" onClick={() => setRows(rows.filter((_, j) => j !== i))}>Bỏ</Button>}
          </div>
        ))}
        <Button type="button" variant="ghost" size="sm" onClick={() => setRows([...rows, NEW_ROW])}>Thêm dòng</Button>
      </fieldset>
      <ErrorNote error={error} />
      <div className="flex gap-2">
        <Button type="submit" disabled={pending}>{submitLabel}</Button>
        {onCancel && <Button type="button" variant="ghost" onClick={onCancel}>Hủy</Button>}
      </div>
    </form>
  )
}
