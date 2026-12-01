import { session } from '@/shared/lib/session'

/** Lỗi API đã đổi từ ProblemDetail: {@code code} để rẽ nhánh, {@code message} để hiển thị. */
export class ApiError extends Error {
  readonly status: number
  readonly code: string

  constructor(status: number, code: string, message: string) {
    super(message)
    this.status = status
    this.code = code
  }
}

type Options = { method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'; body?: unknown }

async function send(path: string, { method = 'GET', body }: Options): Promise<Response> {
  const headers: Record<string, string> = {}
  const token = session.token()
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'

  let response: Response
  try {
    response = await fetch(`/api/v1${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'network', 'Không kết nối được máy chủ. Hãy kiểm tra mạng rồi thử lại.')
  }
  if (response.ok) return response

  // Token hết hạn giữa chừng: xóa phiên để router đưa về trang đăng nhập
  if (response.status === 401 && token) session.clear()
  const problem = (await response.json().catch(() => null)) as { code?: string; detail?: string } | null
  throw new ApiError(
    response.status,
    problem?.code ?? 'unknown',
    problem?.detail ?? (response.status === 401 ? 'Phiên đăng nhập đã hết hạn.' : 'Có lỗi xảy ra.'),
  )
}

export async function api<T = void>(path: string, options: Options = {}): Promise<T> {
  const response = await send(path, options)
  const text = await response.text()
  return (text ? JSON.parse(text) : undefined) as T
}

/** Tải file cần đăng nhập (chứng chỉ, báo cáo) rồi lưu về máy. */
export async function downloadFile(path: string, fileName: string): Promise<void> {
  const blob = await (await send(path, {})).blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  link.click()
  URL.revokeObjectURL(url)
}
