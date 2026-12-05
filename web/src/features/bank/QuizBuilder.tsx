import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '@/shared/api/http'
import type { Difficulty } from '@/shared/api/types'
import { field } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Select, TextField } from '@/shared/ui/form'
import { Input } from '@/shared/ui/input'
import { Panel } from '@/shared/ui/layout'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'
import { GrantAttempts } from './GrantAttempts'
import { DIFFICULTY } from './types'

type Row = { topic: string; difficulty: Difficulty; count: number }
type Quiz = { id: string; title: string; matrix: Row[]; durationMinutes: number; maxAttempts: number; passPercent: number }
const NEW_ROW: Row = { topic: '', difficulty: 'EASY', count: 1 }

export function QuizBuilder({ courseId }: { courseId: string }) {
  const client = useQueryClient()
  const [rows, setRows] = useState<Row[]>([NEW_ROW])
  const setRow = (index: number, values: Partial<Row>) => setRows(rows.map((r, i) => (i === index ? { ...r, ...values } : r)))
  const list = useQuery({ queryKey: ['quizzes', courseId], queryFn: () => api<Quiz[]>(`/courses/${courseId}/quizzes`) })
  const create = useMutation({
    mutationFn: ({ data }: { data: FormData; form: HTMLFormElement }) =>
      api(`/courses/${courseId}/quizzes`, {
        method: 'POST',
        body: {
          title: field(data, 'title'),
          matrix: rows,
          durationMinutes: Number(field(data, 'duration')),
          maxAttempts: Number(field(data, 'attempts')),
          passPercent: Number(field(data, 'pass')),
          scoringMode: field(data, 'scoring'),
          gradePolicy: field(data, 'policy'),
        },
      }),
    onSuccess: (_result, input) => {
      input.form.reset()
      setRows([NEW_ROW])
      return client.invalidateQueries({ queryKey: ['quizzes', courseId] })
    },
  })

  return (
    <div className="space-y-4">
      <Panel title="Tạo bài kiểm tra">
        <form className="space-y-3" onSubmit={onSubmit((data, form) => create.mutate({ data, form }))}>
          <TextField label="Tên bài kiểm tra" name="title" required />
          <div className="grid gap-3 sm:grid-cols-3">
            <TextField label="Thời gian (phút)" name="duration" type="number" min={1} max={600} defaultValue={15} required />
            <TextField label="Số lượt làm" name="attempts" type="number" min={1} max={20} defaultValue={2} required />
            <TextField label="Điểm đạt (%)" name="pass" type="number" min={0} max={100} defaultValue={50} required />
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Cách chấm">{(id) => (
              <Select id={id} name="scoring">
                <option value="ALL_OR_NOTHING">Đúng hoàn toàn mới có điểm</option>
                <option value="PARTIAL">Chấm một phần cho câu nhiều đáp án</option>
              </Select>
            )}</Field>
            <Field label="Điểm của bài">{(id) => (
              <Select id={id} name="policy">
                <option value="HIGHEST">Lượt cao nhất</option>
                <option value="LATEST">Lượt gần nhất</option>
                <option value="AVERAGE">Trung bình các lượt</option>
              </Select>
            )}</Field>
          </div>
          <fieldset className="space-y-2">
            <legend className="mb-1 font-bold">Ma trận đề: chủ đề, độ khó, số câu</legend>
            {rows.map((row, i) => (
              <div key={i} className="flex flex-wrap gap-2">
                <Input aria-label="Chủ đề" placeholder="Chủ đề" className="min-w-40 flex-1" value={row.topic} onChange={(e) => setRow(i, { topic: e.target.value })} required />
                <Select aria-label="Độ khó" className="w-auto" value={row.difficulty} onChange={(e) => setRow(i, { difficulty: e.target.value as Difficulty })}>
                  {Object.entries(DIFFICULTY).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                </Select>
                <Input aria-label="Số câu" type="number" min={1} max={100} className="w-20" value={row.count} onChange={(e) => setRow(i, { count: Number(e.target.value) })} required />
                {rows.length > 1 && <Button type="button" variant="ghost" size="sm" onClick={() => setRows(rows.filter((_, j) => j !== i))}>Bỏ</Button>}
              </div>
            ))}
            <Button type="button" variant="ghost" size="sm" onClick={() => setRows([...rows, NEW_ROW])}>Thêm dòng</Button>
          </fieldset>
          <ErrorNote error={create.error} />
          <Button type="submit" disabled={create.isPending}>Tạo bài kiểm tra</Button>
        </form>
      </Panel>
      <QueryView query={list} isEmpty={(d) => d.length === 0} empty={<Empty title="Chưa có bài kiểm tra">Thêm câu hỏi vào ngân hàng, tạo bài kiểm tra, rồi gắn vào một bài học.</Empty>}>
        {(items) => (
          <ul className="surface divide-y divide-border">
            {items.map((quiz) => (
              <li key={quiz.id} className="px-4 py-3">
                <p className="font-bold">{quiz.title}</p>
                <p className="text-sm text-muted-foreground">
                  {quiz.matrix.reduce((sum, r) => sum + r.count, 0)} câu, {quiz.durationMinutes} phút, {quiz.maxAttempts} lượt, đạt từ {quiz.passPercent}%
                </p>
                <GrantAttempts courseId={courseId} quizId={quiz.id} />
              </li>
            ))}
          </ul>
        )}
      </QueryView>
    </div>
  )
}
