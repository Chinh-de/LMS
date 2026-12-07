import { Button } from '@/shared/ui/button'
import { Field, Textarea, onSubmit } from '@/shared/ui/form'
import { ErrorNote } from '@/shared/ui/states'
import type { CardDraft } from './types'

type Props = {
  card?: CardDraft
  submitLabel: string
  pending: boolean
  error: unknown
  onSave: (draft: CardDraft, form: HTMLFormElement) => void
  onCancel?: () => void
}

/** Độ dài tối đa theo đặc tả: mặt trước 500, mặt sau 2000 ký tự. Server vẫn kiểm tra lại. */
export function CardForm({ card, submitLabel, pending, error, onSave, onCancel }: Props) {
  return (
    <form
      className="space-y-3"
      onSubmit={onSubmit((data, form) =>
        onSave({ front: String(data.get('front')).trim(), back: String(data.get('back')).trim() }, form),
      )}
    >
      <Field label="Mặt trước">
        {(id) => <Textarea id={id} name="front" required maxLength={500} defaultValue={card?.front} className="min-h-16" />}
      </Field>
      <Field label="Mặt sau">
        {(id) => <Textarea id={id} name="back" required maxLength={2000} defaultValue={card?.back} />}
      </Field>
      <ErrorNote error={error} />
      <div className="flex flex-wrap gap-2">
        <Button type="submit" disabled={pending}>
          {submitLabel}
        </Button>
        {onCancel && (
          <Button type="button" variant="outline" onClick={onCancel}>
            Hủy
          </Button>
        )}
      </div>
    </form>
  )
}
