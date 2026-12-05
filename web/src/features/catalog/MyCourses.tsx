import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { api, downloadFile } from '@/shared/api/http'
import type { Page } from '@/shared/api/types'
import { Button } from '@/shared/ui/button'
import { Card, CardContent } from '@/shared/ui/card'
import { ColumnChart, Donut, DonutTotal } from '@/shared/ui/charts'
import { Pager, Panel, ProgressBar } from '@/shared/ui/layout'
import { Empty, ErrorNote, QueryView } from '@/shared/ui/states'

type Enrollment = {
  enrollmentId: string
  courseId: string
  title: string
  published: boolean
  progressPercent: number
  completed: boolean
}

/** Tổng quan việc học, tính trên tối đa 100 khóa đã đăng ký. */
function LearningSummary() {
  const all = useQuery({ queryKey: ['enrollments', 'summary'], queryFn: () => api<Page<Enrollment>>('/enrollments?page=0&size=100') })
  const items = all.data?.items ?? []
  if (items.length === 0) return null
  const done = items.filter((e) => e.completed).length
  const doing = items.filter((e) => !e.completed && e.progressPercent > 0).length
  const average = Math.round(items.reduce((sum, e) => sum + e.progressPercent, 0) / items.length)
  return (
    <div className="mb-5 grid gap-4 lg:grid-cols-2">
      <Panel title="Tình trạng khóa học">
        <Donut
          parts={[
            { key: 'done', label: 'Hoàn thành', value: done },
            { key: 'doing', label: 'Đang học', value: doing },
            { key: 'idle', label: 'Chưa bắt đầu', value: items.length - done - doing },
          ]}
          caption={<DonutTotal value={`${average}%`} label="tiến độ TB" />}
        />
      </Panel>
      <Panel title="Tiến độ từng khóa">
        <ColumnChart max={100} unit="phần trăm" points={items.slice(0, 6).map((e) => ({ key: e.enrollmentId, label: e.title.length > 18 ? `${e.title.slice(0, 17)}…` : e.title, value: e.progressPercent }))} />
      </Panel>
    </div>
  )
}

export function MyCourses() {
  const [page, setPage] = useState(0)
  const query = useQuery({ queryKey: ['enrollments', page], queryFn: () => api<Page<Enrollment>>(`/enrollments?page=${page}&size=9`) })
  const certificate = useMutation({
    mutationFn: (id: string) => downloadFile(`/enrollments/${id}/certificate`, 'chung-chi.pdf'),
  })

  const client = useQueryClient()
  const leave = useMutation({
    mutationFn: (id: string) => api(`/enrollments/${id}`, { method: 'DELETE' }),
    onSuccess: () => client.invalidateQueries({ queryKey: ['enrollments'] }),
  })

  return (
    <QueryView query={query} isEmpty={(d) => d.total === 0} empty={<Empty title="Bạn chưa đăng ký khóa nào">Vào mục Khám phá để chọn khóa.</Empty>}>
      {(data) => (
        <>
          <LearningSummary />
          <ErrorNote error={certificate.error ?? leave.error} />
          <ul className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {data.items.map((item) => (
              <li key={item.enrollmentId}>
                <Card variant="clay" className="h-full overflow-hidden pt-0 pb-5">
                  <div aria-hidden className="stripes h-4 border-b-[3px] border-border-strong" />
                  <CardContent className="flex h-full flex-col gap-3 px-5">
                    <h3 className="text-lg font-semibold break-words">{item.title}</h3>
                    <ProgressBar percent={item.progressPercent} label={`Tiến độ ${item.title}`} />
                    <div className="mt-auto flex flex-wrap gap-2">
                      {item.published ? (
                        <Button asChild>
                          <Link to={`/learn/${item.courseId}`}>{item.completed ? 'Xem lại' : 'Học tiếp'}</Link>
                        </Button>
                      ) : (
                        <p className="text-muted-foreground">Khóa đang được giảng viên tạm ẩn.</p>
                      )}
                      {!item.completed && (
                        <Button
                          variant="ghost"
                          size="sm"
                          disabled={leave.isPending}
                          onClick={() => window.confirm(`Hủy đăng ký "${item.title}"? Tiến độ được giữ lại nếu bạn đăng ký lại.`) && leave.mutate(item.enrollmentId)}
                        >
                          Hủy đăng ký
                        </Button>
                      )}
                      {item.completed && (
                        <Button variant="outline" onClick={() => certificate.mutate(item.enrollmentId)} disabled={certificate.isPending}>
                          Tải chứng chỉ
                        </Button>
                      )}
                      {item.completed && (
                        <Button asChild variant="ghost" size="sm">
                          <Link to={`/certificates?code=${item.enrollmentId}`}>Link kiểm tra chứng chỉ</Link>
                        </Button>
                      )}
                    </div>
                  </CardContent>
                </Card>
              </li>
            ))}
          </ul>
          <Pager page={data.page} size={data.size} total={data.total} onPage={setPage} />
        </>
      )}
    </QueryView>
  )
}
