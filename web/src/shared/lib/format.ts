const dateTime = new Intl.DateTimeFormat('vi-VN', { dateStyle: 'short', timeStyle: 'short' })

export const formatDateTime = (iso: string) => dateTime.format(new Date(iso))

/** Giá trị cho ô datetime-local (giờ máy người dùng) từ chuỗi ISO. */
export function toLocalInput(iso: string | null): string {
  if (!iso) return ''
  const date = new Date(iso)
  return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16)
}

export const fromLocalInput = (value: string): string | null => (value ? new Date(value).toISOString() : null)

/** Đọc một ô chữ của form không kiểm soát. */
export const field = (form: FormData, name: string): string => String(form.get(name) ?? '').trim()
