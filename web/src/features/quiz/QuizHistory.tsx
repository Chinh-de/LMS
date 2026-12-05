import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { api } from '@/shared/api/http'
import type { Page } from '@/shared/api/types'
import { formatDateTime } from '@/shared/lib/format'
import { AiText } from '@/shared/ui/ai-text'
import { Button } from '@/shared/ui/button'
import { ColumnChart } from '@/shared/ui/charts'
import { Pager, Panel } from '@/shared/ui/layout'
import { Empty, QueryView } from '@/shared/ui/states'
import { AttemptReview } from './AttemptReview'

type Entry = {
  attemptId: string
  courseId: string
  courseTitle: string
  quizTitle: string
  number: number
  submittedAt: string
  scorePercent: number
  passed: boolean
}

export function QuizHistory() {
  const [page, setPage] = useState(0)
  const [reviewing, setReviewing] = useState<string | null>(null)
  const history = useQuery({ queryKey: ['attempt-history', page], queryFn: () => api<Page<Entry>>(`/attempts/mine?page=${page}&size=15`) })

  return (
    <QueryView query={history} isEmpty={(d) => d.total === 0} empty={<Empty title="Bạn chưa nộp bài kiểm tra nào" />}>
      {(data) => (
        <>
          <div className="mb-5">
            <Panel title="Điểm các lượt trên trang này, cũ đến mới">
              <ColumnChart max={100} unit="phần trăm" points={[...data.items].reverse().map((item) => ({ key: item.attemptId, label: `${item.quizTitle.slice(0, 12)} #${item.number}`, value: item.scorePercent }))} />
            </Panel>
          </div>
          <ul className="surface divide-y divide-border">
            {data.items.map((item) => (
              <li key={item.attemptId} className="flex flex-wrap items-center justify-between gap-3 px-4 py-3">
                <div className="min-w-0">
                  <p className="font-bold break-words">{item.quizTitle}, lượt {item.number}</p>
                  <p><Link to={`/learn/${item.courseId}`} className="text-link underline">{item.courseTitle}</Link></p>
                  <p className="text-sm text-muted-foreground">Nộp {formatDateTime(item.submittedAt)}</p>
                </div>
                <div className="order-last w-full space-y-3">
                  <Button variant="outline" size="sm" aria-expanded={reviewing === item.attemptId}
                    onClick={() => setReviewing(reviewing === item.attemptId ? null : item.attemptId)}>
                    {reviewing === item.attemptId ? 'Ẩn bài làm' : 'Xem lại bài làm'}
                  </Button>
                  {reviewing === item.attemptId && <AttemptReview attemptId={item.attemptId} />}
                  <AiText path={`/attempts/${item.attemptId}/feedback`} label="Nhận xét bài làm bằng AI" />
                </div>
                <p className={`rounded-md border-2 border-border-strong px-3 py-1 font-bold ${item.passed ? 'bg-secondary' : 'bg-tint-peach'}`}>
                  {item.scorePercent}%, {item.passed ? 'đạt' : 'chưa đạt'}
                </p>
              </li>
            ))}
          </ul>
          <Pager page={data.page} size={data.size} total={data.total} onPage={setPage} />
        </>
      )}
    </QueryView>
  )
}
