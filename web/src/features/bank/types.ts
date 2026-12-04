import type { Difficulty, QuestionType } from '@/shared/api/types'

export const DIFFICULTY: Record<Difficulty, string> = { EASY: 'Dễ', MEDIUM: 'Trung bình', HARD: 'Khó' }
export const QUESTION_TYPE: Record<QuestionType, string> = {
  SINGLE_CHOICE: 'Một đáp án',
  MULTIPLE_CHOICE: 'Nhiều đáp án',
  TRUE_FALSE: 'Đúng hoặc sai',
  SHORT_ANSWER: 'Điền ngắn',
}

export type QuestionDraft = {
  topic: string
  difficulty: Difficulty
  type: QuestionType
  text: string
  options: { text: string; correct: boolean }[]
  acceptedAnswers: string[]
}
export type BankQuestion = QuestionDraft & { id: string }
