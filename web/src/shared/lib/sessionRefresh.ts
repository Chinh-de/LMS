import { api } from '@/shared/api/http'
import { session } from './session'

/** Token sống 30 phút (backend NimbusTokenIssuer); đổi token sau 20 phút để luôn còn dư thời gian. */
const REFRESH_EVERY_MS = 20 * 60 * 1000

/**
 * Giữ phiên khi trang còn mở, để làm bài kiểm tra hay xem video dài không bị đăng xuất giữa chừng.
 * Token cũ phải còn hợp lệ: đổi mật khẩu hay bị khóa thì lần gọi sau trả 401 và phiên kết thúc như bình thường.
 */
export function keepSessionAlive(): () => void {
  const timer = window.setInterval(() => {
    if (!session.token()) return
    api<{ accessToken: string }>('/auth/refresh', { method: 'POST' }).then(
      ({ accessToken }) => session.start(accessToken),
      // Lỗi mạng thì để lần sau thử lại; 401 đã được api xử lý bằng cách xóa phiên
      () => {},
    )
  }, REFRESH_EVERY_MS)
  return () => window.clearInterval(timer)
}
