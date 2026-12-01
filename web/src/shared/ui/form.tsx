import type { ComponentProps, FormEvent, ReactNode } from 'react'
import { useId } from 'react'
import { cn } from 'cn'
import { Input } from './input'
import { Label } from './label'

const control =
  'w-full rounded-md border border-input bg-background px-3 text-base disabled:opacity-50'

/** Nhãn đặt trên ô nhập; id được nối tự động. */
export function Field({ label, hint, children }: { label: string; hint?: string; children: (id: string) => ReactNode }) {
  const id = useId()
  return (
    <div className="space-y-1.5">
      <Label htmlFor={id}>{label}</Label>
      {children(id)}
      {hint && <p className="text-sm text-muted-foreground">{hint}</p>}
    </div>
  )
}

export function TextField({ label, hint, ...props }: ComponentProps<typeof Input> & { label: string; hint?: string }) {
  return (
    <Field label={label} hint={hint}>
      {(id) => <Input id={id} {...props} />}
    </Field>
  )
}

export function Select({ className, ...props }: ComponentProps<'select'>) {
  return <select className={cn(control, 'h-11', className)} {...props} />
}

export function Textarea({ className, ...props }: ComponentProps<'textarea'>) {
  return <textarea className={cn(control, 'min-h-28 py-2', className)} {...props} />
}

/** Gọi {@code onData} với dữ liệu form; không để trình duyệt tải lại trang. */
export const onSubmit =
  (onData: (data: FormData, form: HTMLFormElement) => void) => (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    onData(new FormData(event.currentTarget), event.currentTarget)
  }
