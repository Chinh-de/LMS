import { useMutation } from '@tanstack/react-query'
import { useCallback, useEffect, useRef, useState } from 'react'
import { api, ApiError } from '@/shared/api/http'
import type { Answer, Answers, Attempt } from './types'

const AUTOSAVE_DELAY_MS = 1200

export type SaveState = 'idle' | 'saving' | 'saved' | 'error'

/** Trạng thái một lượt làm: tự lưu theo revision, đếm ngược theo deadline của server, tự nộp. */
export function useAttempt(initial: Attempt, onSubmitted: (attempt: Attempt) => void) {
  const [answers, setAnswers] = useState<Answers>(initial.answers)
  const [saveState, setSaveState] = useState<SaveState>('idle')
  const [remaining, setRemaining] = useState(() => secondsUntil(initial.deadline))
  const latest = useRef(initial.answers)
  const revision = useRef(initial.revision)
  const timer = useRef<number | undefined>(undefined)

  const submit = useMutation({
    mutationFn: () => {
      window.clearTimeout(timer.current)
      return api<Attempt>(`/attempts/${initial.attemptId}/submission`, {
        method: 'POST',
        body: { revision: ++revision.current, answers: latest.current },
      })
    },
    onSuccess: onSubmitted,
  })

  const save = useCallback(function send() {
    const sending = ++revision.current
    setSaveState('saving')
    api(`/attempts/${initial.attemptId}/answers`, {
      method: 'PUT',
      body: { revision: sending, answers: latest.current },
    }).then(
      // Chỉ báo "đã lưu" cho bản mới nhất
      () => sending === revision.current && setSaveState('saved'),
      (error: unknown) => {
        if (error instanceof ApiError && error.code === 'attempt_closed') return
        setSaveState('error')
        // Mạng lỗi: thử lại sau, server bỏ qua bản cũ nên gửi lại an toàn
        timer.current = window.setTimeout(send, 5000)
      },
    )
  }, [initial.attemptId])

  const answer = useCallback(
    (questionId: string, value: Answer) => {
      latest.current = { ...latest.current, [questionId]: value }
      setAnswers(latest.current)
      window.clearTimeout(timer.current)
      timer.current = window.setTimeout(save, AUTOSAVE_DELAY_MS)
    },
    [save],
  )

  const { mutate: submitNow } = submit
  useEffect(() => {
    let sent = false
    const tick = window.setInterval(() => {
      const left = secondsUntil(initial.deadline)
      setRemaining(left)
      if (left === 0 && !sent) {
        sent = true
        submitNow()
      }
    }, 1000)
    return () => {
      window.clearInterval(tick)
      window.clearTimeout(timer.current)
    }
  }, [initial.deadline, submitNow])

  return { answers, answer, saveState, remaining, submit }
}

function secondsUntil(deadline: string) {
  return Math.max(0, Math.round((new Date(deadline).getTime() - Date.now()) / 1000))
}
