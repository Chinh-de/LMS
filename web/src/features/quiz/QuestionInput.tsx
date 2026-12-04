import { Input } from '@/shared/ui/input'
import type { Answer, Question } from './types'

type Props = { index: number; question: Question; value?: Answer; onChange: (answer: Answer) => void }

export function QuestionInput({ index, question, value, onChange }: Props) {
  const selected = value?.selected ?? []
  const multiple = question.type === 'MULTIPLE_CHOICE'

  return (
    <fieldset className="rounded-md border border-border p-4">
      <legend className="px-1 font-bold">Câu {index + 1}</legend>
      <p id={`q-${question.questionId}`} className="mb-3 whitespace-pre-wrap">
        {question.text}
      </p>
      {question.type === 'SHORT_ANSWER' ? (
        <Input aria-labelledby={`q-${question.questionId}`} maxLength={500} value={value?.text ?? ''} onChange={(e) => onChange({ text: e.target.value })} />
      ) : (
        <div className="space-y-2">
          {multiple && <p className="text-sm text-muted-foreground">Chọn tất cả đáp án đúng.</p>}
          {question.options.map((option, i) => (
            <label key={i} className="flex min-h-11 cursor-pointer items-center gap-3 rounded-md border border-input px-3 py-2 hover:bg-accent has-checked:border-2 has-checked:border-border-strong has-checked:bg-secondary">
              <input
                type={multiple ? 'checkbox' : 'radio'}
                name={question.questionId}
                className="size-5 shrink-0 accent-[var(--color-foreground)]"
                checked={selected.includes(i)}
                onChange={(e) =>
                  onChange({
                    selected: multiple
                      ? e.target.checked ? [...selected, i] : selected.filter((s) => s !== i)
                      : [i],
                  })
                }
              />
              <span className="break-words">{option}</span>
            </label>
          ))}
        </div>
      )}
    </fieldset>
  )
}
