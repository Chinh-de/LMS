# web

React 19, Vite, TanStack Query, React Router, Tailwind v4, shadcn/ui. **Chỉ dùng pnpm.**
Giao diện theo `../design-system/lms/MASTER.md`; không emoji; icon từ `@phosphor-icons/react`.

    pnpm install
    pnpm dev          # http://localhost:5173, cần API ở :8080
    pnpm check        # typecheck, lint (gồm ranh giới), vitest, build
    pnpm e2e          # Playwright; hệ thống phải đang chạy

## Ranh giới (ESLint `boundaries` chặn)
- `src/app/`: khung, route, `RequirePermission`. `src/pages/`: ghép feature thành trang.
- `src/features/<tên>/`: một feature; chỉ lộ ra qua `index.ts`. **Feature không import feature khác.**
- `src/shared/`: `api/http.ts` (client gọi API), `ui/` (component shadcn), `lib/`, `styles/`.

## Ai sở hữu feature nào
Feature `payment`, `promotion`, `review`, `flashcard` thuộc chủ module cùng tên. Mọi thứ còn lại thuộc Định.
Route, menu, quyền, trang và chỗ cắm component đã có sẵn: chủ module chỉ sửa trong feature và trang của mình.
Cần sửa khung hay `shared/` thì mở issue.

## Quy ước
- Gọi API qua `shared/api/http.ts`; đường dẫn và JSON khớp `infra/demo/lms.postman_collection.json`.
- Dữ liệu server qua TanStack Query; không tự cache bằng `useState` + `useEffect`.
- Ẩn hiện chức năng theo danh sách quyền server trả (`/auth/me`, cây khóa), không tự suy từ vai trò.
- Test component bằng Testing Library cạnh file (`*.test.tsx`).
- Mẫu: đọc một feature cũ trong `src/features/`.
