/** Chỉ nhận đường dẫn nội bộ, để link đăng nhập không đưa người dùng sang trang lạ. */
export function safeReturnTo(value: string | null): string {
  return value && value.startsWith('/') && !value.startsWith('//') && !value.includes('\\') && value !== '/login'
    ? value
    : '/courses'
}
