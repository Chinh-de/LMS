import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import { QuizForm, type QuizDraft } from './QuizForm'

afterEach(cleanup)

const quiz: QuizDraft = {
  title: 'Giữa kỳ',
  matrix: [{ topic: 'MVC', difficulty: 'HARD', count: 3 }],
  durationMinutes: 20,
  maxAttempts: 3,
  passPercent: 70,
  scoringMode: 'PARTIAL',
  gradePolicy: 'LATEST',
  opensAt: null,
  closesAt: null,
}

test('sửa bài kiểm tra điền sẵn mọi trường và gửi lại đủ', () => {
  const onSave = vi.fn()
  render(<QuizForm initial={quiz} topics={[{ topic: 'MVC', difficulty: 'HARD', available: 5 }]} submitLabel="Lưu thay đổi" pending={false} error={null} onSave={onSave} />)

  fireEvent.change(screen.getByLabelText('Điểm đạt (%)'), { target: { value: '60' } })
  fireEvent.click(screen.getByRole('button', { name: 'Lưu thay đổi' }))

  expect(onSave).toHaveBeenCalledWith({ ...quiz, passPercent: 60 })
})
