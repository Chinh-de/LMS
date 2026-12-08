import { useState } from 'react'
import { field, fromLocalInput } from '@/shared/lib/format'
import { Button } from '@/shared/ui/button'
import { Field, onSubmit, Select, TextField } from '@/shared/ui/form'
import { ErrorNote } from '@/shared/ui/states'
import type { CouponDraft, CourseOption, DiscountType } from './types'

type Props = {
  courses: CourseOption[]
  pending: boolean
  error: unknown
  onSave: (draft: CouponDraft, form: HTMLFormElement) => void
}

/** Form tạo mã; độ dài mã, mức giảm và thời gian do server kiểm tra lại. */
export function CouponForm({ courses, pending, error, onSave }: Props) {
  const [type, setType] = useState<DiscountType>('PERCENT')

  const save = (data: FormData, form: HTMLFormElement) => {
    const maxUses = field(data, 'maxUses')
    onSave(
      {
        code: field(data, 'code'),
        type,
        value: Number(field(data, 'value')),
        startsAt: fromLocalInput(field(data, 'startsAt')) ?? '',
        endsAt: fromLocalInput(field(data, 'endsAt')) ?? '',
        maxUses: maxUses ? Number(maxUses) : null,
        courseId: field(data, 'courseId') || null,
      },
      form,
    )
  }

  return (
    <form className="grid gap-3 sm:grid-cols-2" onSubmit={onSubmit(save)}>
      <TextField label="Mã" name="code" hint="4-20 chữ hoặc số, không phân biệt hoa thường." minLength={4} maxLength={20} pattern="[A-Za-z0-9]+" autoComplete="off" required />
      <Field label="Loại giảm">
        {(id) => (
          <Select id={id} name="type" value={type} onChange={(e) => setType(e.target.value as DiscountType)}>
            <option value="PERCENT">Theo phần trăm</option>
            <option value="AMOUNT">Theo số tiền</option>
          </Select>
        )}
      </Field>
      {type === 'PERCENT' ? (
        <TextField key="percent" label="Mức giảm (%)" name="value" type="number" min={1} max={100} step={1} required />
      ) : (
        <TextField key="amount" label="Mức giảm (VND)" name="value" type="number" min={1} step={1} required />
      )}
      <TextField label="Tổng lượt tối đa" name="maxUses" type="number" min={1} step={1} hint="Để trống là không giới hạn." />
      <TextField label="Bắt đầu" name="startsAt" type="datetime-local" required />
      <TextField label="Kết thúc" name="endsAt" type="datetime-local" required />
      <Field label="Áp dụng cho">
        {(id) => (
          <Select id={id} name="courseId" defaultValue="">
            <option value="">Mọi khóa</option>
            {courses.map((course) => (
              <option key={course.id} value={course.id}>{course.title}</option>
            ))}
          </Select>
        )}
      </Field>
      <div className="space-y-2 sm:col-span-2">
        <ErrorNote error={error} />
        <Button type="submit" disabled={pending}>Tạo mã</Button>
      </div>
    </form>
  )
}
