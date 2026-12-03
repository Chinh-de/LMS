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
| Feature | Chủ |
| --- | --- |
| `auth`, `learning` (trừ `player/`) | Phúc |
| `catalog`, `authoring` (trừ `AssetUpload`) | Huy |
| `learning/player`, `authoring/AssetUpload` | Định |
| `bank`, `quiz`, `assignments` | Phong |
| `discussion`, `notifications`, `report`, `admin`, `app/`, `shared/` | Mirinda |

Trang trong `pages/` thuộc chủ của feature chính mà trang đó ghép.

## Quy ước
- Gọi API qua `shared/api/http.ts`; đường dẫn và JSON khớp `infra/demo/lms.postman_collection.json`.
- Dữ liệu server qua TanStack Query; không tự cache bằng `useState` + `useEffect`.
- Ẩn hiện chức năng theo danh sách quyền server trả (`/auth/me`, cây khóa), không tự suy từ vai trò.
- Test component bằng Testing Library cạnh file (`*.test.tsx`).
- Tham chiếu: `git ls-tree -r --name-only reference-v1 -- web/src/features/<tên>`.
