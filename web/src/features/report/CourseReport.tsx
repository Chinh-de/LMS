import { useMutation, useQuery } from '@tanstack/react-query'
import { api, downloadFile } from '@/shared/api/http'
import { Button } from '@/shared/ui/button'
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

export function CourseReport({ courseId }: { courseId: string }) {
  const report = useQuery({ queryKey: ['report', courseId], queryFn: () => api<Report>(`/courses/${courseId}/report`) })
  const exporting = useMutation({
    mutationFn: (format: 'pdf' | 'xlsx') => downloadFile(`/courses/${courseId}/report/export?format=${format}`, `bao-cao.${format}`),
  })

  return (
    <QueryView query={report}>
      {(data) => {
        const most = Math.max(1, ...data.scoreBands.map((b) => b.students))
        return (
          <div className="space-y-4">
            <div className="flex flex-wrap gap-2">
              <Button variant="outline" onClick={() => exporting.mutate('pdf')} disabled={exporting.isPending}>Xuất PDF</Button>
              <Button variant="outline" onClick={() => exporting.mutate('xlsx')} disabled={exporting.isPending}>Xuất Excel</Button>
            </div>
            <ErrorNote error={exporting.error} />
            <dl className="grid gap-3 sm:grid-cols-3">
              {[
                ['Số học viên', data.studentCount],
                ['Tỉ lệ hoàn thành', `${data.completionRate}%`],
                ['Điểm trung bình', data.averageScore === null ? 'Chưa có' : `${data.averageScore}%`],
              ].map(([label, value]) => (
                <div key={label} className="rounded-md border border-border p-4">
                  <dt className="text-muted-foreground">{label}</dt>
                  <dd className="font-heading text-3xl font-bold">{value}</dd>
                </div>
              ))}
            </dl>
            <Panel title="Phân bố điểm">
              <ul className="space-y-2">
                {data.scoreBands.map((band) => (
                  <li key={band.label} className="grid grid-cols-[7rem_1fr_3rem] items-center gap-2">
                    <span>{band.label}</span>
                    <span aria-hidden className="h-5 rounded-sm bg-foreground" style={{ width: `${(band.students / most) * 100}%` }} />
                    <span className="text-right font-bold">{band.students}</span>
                  </li>
                ))}
              </ul>
            </Panel>
            <Panel title="Học viên">
              {data.rows.length === 0 ? <Empty title="Chưa có học viên" /> : (
                <div className="overflow-x-auto">
                  <table className="w-full min-w-xl text-left">
                    <thead><tr className="border-b-2 border-border-strong"><th className="py-2">Họ tên</th><th>Email</th><th className="w-48">Tiến độ</th><th className="text-right">Điểm</th></tr></thead>
                    <tbody>
                      {data.rows.map((row) => (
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
