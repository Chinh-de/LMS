import { api } from '@/shared/api/http'
import { session } from './session'

/** Gia hạn khi token còn dưới 10 phút (token sống 30 phút, backend NimbusTokenIssuer). */
const RENEW_BEFORE_MS = 10 * 60 * 1000
const CHECK_EVERY_MS = 60 * 1000

/**
 * Giữ phiên khi trang còn mở, để làm bài kiểm tra hay xem video dài không bị đăng xuất giữa chừng.
 * Tính theo hạn ghi trong token chứ không theo lúc mở trang, nên tải lại trang vẫn gia hạn kịp.
 * Server chỉ gia hạn token còn hợp lệ và phiên dưới 8 giờ.
 */
export function keepSessionAlive(): () => void {
  let pending = false
  const check = () => {
    const token = session.token()
    if (!token || pending || expiresInMs(token) > RENEW_BEFORE_MS) return
    pending = true
    api<{ accessToken: string }>('/auth/refresh', { method: 'POST' }).then(
      ({ accessToken }) => {
        // Đã đăng xuất hay đổi tài khoản trong lúc chờ thì không được đặt lại token cũ
        if (session.token() === token) session.start(accessToken)
      },
      // Lỗi mạng thì lần kiểm tra sau thử lại; 401 đã được api xử lý bằng cách xóa phiên
      () => {},
    ).finally(() => {
      pending = false
    })
  }
  check()
  const timer = window.setInterval(check, CHECK_EVERY_MS)
  return () => window.clearInterval(timer)
}

/** Đọc exp trong phần thân JWT; token không đọc được thì coi như sắp hết hạn để thử gia hạn. */
function expiresInMs(token: string): number {
  try {
    const body = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    const { exp } = JSON.parse(atob(body)) as { exp?: number }
    return typeof exp === 'number' ? exp * 1000 - Date.now() : 0
  } catch {
    return 0
  }
}
