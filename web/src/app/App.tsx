import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { createBrowserRouter, RouterProvider } from 'react-router'
import { ApiError } from '@/shared/api/http'
import { session } from '@/shared/lib/session'
import { keepSessionAlive } from '@/shared/lib/sessionRefresh'
import { routes } from './routes'

export function App() {
  const [client] = useState(
    () =>
      new QueryClient({
        defaultOptions: {
          queries: {
            staleTime: 10_000,
            // Lỗi 4xx thử lại cũng vẫn lỗi; chỉ thử lại khi mạng hoặc máy chủ trục trặc
            retry: (count, error) => count < 2 && !(error instanceof ApiError && error.status >= 400 && error.status < 500),
          },
        },
      }),
  )
  const [router] = useState(() => createBrowserRouter(routes))
  // Gia hạn token trước khi hết hạn, để không bị đăng xuất giữa lúc làm bài
  useEffect(() => keepSessionAlive(), [])
  // Đăng xuất hoặc hết phiên: xóa dữ liệu đã tải của người trước. Chỉ chạy lúc phiên vừa kết thúc,
  // nên không xóa mất dữ liệu khách đang tải
  useEffect(() => session.subscribe(() => {
    if (!session.token()) client.clear()
  }), [client])
  return (
    <QueryClientProvider client={client}>
      <RouterProvider router={router} />
    </QueryClientProvider>
  )
}
