import { useCallback, useEffect, useRef, useState } from 'react'
import { api } from '@/shared/api/http'
import { SegmentCollector, type Segment } from './segments'

export type WatchResult = { watchedPercent: number; positionSeconds: number; completed: boolean; progressPercent: number }

const SEND_EVERY_MS = 10_000

type Listener = { onResult: (result: WatchResult) => void; onError: (error: unknown) => void }

/** Phần giữ trạng thái, nằm ngoài React vì thay đổi liên tục mà không cần vẽ lại. */
function createReporter(url: string, listener: Listener) {
  const collector = new SegmentCollector()
  let pending: Segment[] = []
  let duration = 0
  let position = 0
  let sentPosition = -1

  return {
    tick(time: number, total: number) {
      if (!Number.isFinite(total) || total <= 0) return
      duration = Math.floor(total)
      position = Math.min(Math.floor(time), duration)
      collector.tick(time)
    },
    flush() {
      pending = pending.concat(collector.drain())
      if (duration < 1 || (pending.length === 0 && position === sentPosition)) return
      const batch = pending.slice(0, 200)
      pending = pending.slice(200)
      sentPosition = position
      const segments = batch
        .map((s) => ({ from: Math.min(s.from, duration), to: Math.min(s.to, duration) }))
        .filter((s) => s.to > s.from)
      api<WatchResult>(url, { method: 'PUT', body: { durationSeconds: duration, positionSeconds: position, segments } }).then(
        (result) => listener.onResult(result),
        (failure: unknown) => {
          pending = batch.concat(pending)
          sentPosition = -1
          listener.onError(failure)
        },
      )
    },
  }
}

/** Gửi các đoạn đã xem mỗi 10 giây, khi tạm dừng và khi rời bài. Gửi lỗi thì giữ lại gửi tiếp. */
export function useWatchReporter(enrollmentId: string, lessonId: string, onResult: (result: WatchResult) => void) {
  const [error, setError] = useState<unknown>(null)
  const onResultRef = useRef(onResult)
  useEffect(() => {
    onResultRef.current = onResult
  })
  const reporter = useRef<ReturnType<typeof createReporter> | null>(null)

  useEffect(() => {
    const current = createReporter(`/enrollments/${enrollmentId}/lessons/${lessonId}/watch`, {
      onResult: (result) => {
        setError(null)
        onResultRef.current(result)
      },
      onError: setError,
    })
    reporter.current = current
    const timer = window.setInterval(current.flush, SEND_EVERY_MS)
    return () => {
      window.clearInterval(timer)
      current.flush()
    }
  }, [enrollmentId, lessonId])

  const tick = useCallback((time: number, total: number) => reporter.current?.tick(time, total), [])
  const flush = useCallback(() => reporter.current?.flush(), [])
  return { tick, flush, error }
}
