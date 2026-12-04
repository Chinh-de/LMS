import type { QuestionType } from '@/shared/api/types'

export type Answer = { selected?: number[]; text?: string | null }
export type Answers = Record<string, Answer>

export type Question = { questionId: string; type: QuestionType; text: string; options: string[] }

export type Attempt = {
  attemptId: string
  quizId: string
  title: string
  number: number
  deadline: string
  revision: number
  questions: Question[]
  answers: Answers
  submittedAt: string | null
  scorePercent: number | null
}
