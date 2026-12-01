/**
 * Token giữ trong sessionStorage để tải lại trang không mất phiên. Rủi ro: mã độc chèn được vào
 * trang sẽ đọc được token, nên giao diện không bao giờ render HTML thô từ người dùng.
 */
const KEY = 'lms.token'
const listeners = new Set<() => void>()

function notify() {
  listeners.forEach((listener) => listener())
}

export const session = {
  token: (): string | null => sessionStorage.getItem(KEY),
  start(token: string) {
    sessionStorage.setItem(KEY, token)
    notify()
  },
  clear() {
    sessionStorage.removeItem(KEY)
    notify()
  },
  subscribe(listener: () => void) {
    listeners.add(listener)
    return () => {
      listeners.delete(listener)
    }
  },
}
