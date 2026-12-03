import type { RouteObject } from 'react-router'

// Mỗi trang là một gói riêng, chỉ tải khi mở tới
const page = (load: () => Promise<{ default: React.ComponentType }>) => async () => ({ Component: (await load()).default })

// Đang làm lại: khung, shell và route theo quyền dựng lại ở issue #3.
// Mỗi người thêm route của feature mình ở đây trong PR màn hình của mình.
export const routes: RouteObject[] = [
  { path: '*', lazy: page(() => import('@/pages/RebuildingPage')) },
]
