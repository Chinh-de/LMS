import { useMutation, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { api, downloadFile } from '@/shared/api/http'
import { TextField } from '@/shared/ui/form'
import { AiText } from '@/shared/ui/ai-text'
import { Button } from '@/shared/ui/button'
import { ColumnChart, Donut, DonutTotal } from '@/shared/ui/charts'
import { Panel, ProgressBar } from '@/shared/ui/layout'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'

type Report = {
  studentCount: number
  completedCount: number
  completionRate: number
  averageScore: number | null
  scoreBands: { label: string; students: number }[]
  rows: { studentName: string; email: string; progressPercent: number; completed: boolean; averageScore: number | null }[]
}

// Bỏ dấu để gõ "nguyen" vẫn ra "Nguyễn"
const plain = (text: string) => text.normalize('NFD').replace(/\p{M}/gu, '').replace(/đ/gi, 'd').toLowerCase()

export function CourseReport({ courseId }: { courseId: string }) {
  const [search, setSearch] = useState('')
  const report = useQuery({ queryKey: ['report', courseId], queryFn: () => api<Report>(`/courses/${courseId}/report`) })
  const exporting = useMutation({
    mutationFn: (format: 'pdf' | 'xlsx') => downloadFile(`/courses/${courseId}/report/export?format=${format}`, `bao-cao.${format}`),
  })

  return (
    <QueryView query={report}>
      {(data) => {
        const needle = plain(search.trim())
        const shown = data.rows.filter((row) => plain(`${row.studentName} ${row.email}`).includes(needle))
        const count = (from: number, to: number) => data.rows.filter((row) => row.progressPercent >= from && row.progressPercent <= to).length
        const progress = [['0%', 0, 0], ['1-25%', 1, 25], ['26-50%', 26, 50], ['51-75%', 51, 75], ['76-99%', 76, 99], ['100%', 100, 100]] as const
        const started = data.rows.filter((row) => !row.completed && row.progressPercent > 0).length
        return (
          <div className="space-y-4">
            <div className="flex flex-wrap gap-2">
              <Button variant="outline" onClick={() => exporting.mutate('pdf')} disabled={exporting.isPending}>Xuất PDF</Button>
              <Button variant="outline" onClick={() => exporting.mutate('xlsx')} disabled={exporting.isPending}>Xuất Excel</Button>
            </div>
            <ErrorNote error={exporting.error} />
            {data.studentCount > 0 && <AiText path={`/courses/${courseId}/report/commentary`} label="Nhận xét số liệu bằng AI" />}
            <dl className="grid gap-3 sm:grid-cols-3">
              {[
                ['Số học viên', data.studentCount],
                ['Tỉ lệ hoàn thành', `${data.completionRate}%`],
                ['Điểm trung bình', data.averageScore === null ? 'Chưa có' : `${data.averageScore}%`],
              ].map(([label, value]) => (
                <div key={label} className="surface p-4">
                  <dt className="text-muted-foreground">{label}</dt>
                  <dd className="font-heading text-3xl font-bold">{value}</dd>
                </div>
              ))}
            </dl>
            <div className="grid gap-4 lg:grid-cols-3">
              <Panel title="Tình trạng học">
                <Donut
                  parts={[
                    { key: 'done', label: 'Hoàn thành', value: data.completedCount },
                    { key: 'doing', label: 'Đang học', value: started },
                    { key: 'idle', label: 'Chưa bắt đầu', value: Math.max(0, data.studentCount - data.completedCount - started) },
                  ]}
                  caption={<DonutTotal value={data.studentCount} label="học viên" />}
                />
              </Panel>
              <Panel title="Phân bố tiến độ">
                <ColumnChart points={progress.map(([label, from, to]) => ({ key: label, label, value: count(from, to) }))} unit="học viên" />
              </Panel>
              <Panel title="Phân bố điểm">
                <ColumnChart points={data.scoreBands.map((band) => ({ key: band.label, label: band.label, value: band.students }))} unit="học viên" />
              </Panel>
            </div>
            <Panel title="Học viên">
              {data.rows.length > 0 && (
                <div className="mb-3 max-w-md">
                  <TextField label="Tìm theo tên hoặc email" type="search" value={search} onChange={(e) => setSearch(e.target.value)} />
                </div>
              )}
              {shown.length === 0 ? <Empty title={search ? 'Không tìm thấy học viên' : 'Chưa có học viên'} /> : (
                <div className="overflow-x-auto">
                  <table className="w-full min-w-xl text-left">
                    <thead><tr className="border-b-2 border-border-strong"><th className="py-2">Họ tên</th><th>Email</th><th className="w-48">Tiến độ</th><th className="text-right">Điểm</th></tr></thead>
                    <tbody>
                      {shown.map((row) => (
                        <tr key={row.email} className="border-b border-border">
                          <td className="py-2 pr-3">{row.studentName}</td>
                          <td className="pr-3">{row.email}</td>
                          <td className="pr-3"><ProgressBar percent={row.progressPercent} label={`Tiến độ của ${row.studentName}`} /></td>
                          <td className="text-right">{row.averageScore === null ? 'Chưa có' : `${row.averageScore}%`}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </Panel>
          </div>
        )
      }}
    </QueryView>
  )
}
