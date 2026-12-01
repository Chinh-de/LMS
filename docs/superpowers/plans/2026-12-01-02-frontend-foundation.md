# Frontend Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Dựng khung React có design system, ranh giới thư mục được kiểm tra tự động và giao diện cho walking skeleton.

**Architecture:** Tổ chức theo feature. `app` → `pages` → `features` → `shared`; chỉ import theo chiều này. API client sinh từ OpenAPI.

**Tech Stack:** React, TypeScript, Vite, TailwindCSS v4, shadcn/ui, TanStack Query, React Router, React Hook Form, Zod, orval, Phosphor Icons, Vitest, Testing Library, MSW, Playwright.

**Mức độ chặt:** trọng tâm kiến trúc nằm ở backend. Frontend cần sạch và tách code khi cần; không thêm luật lint hay cổng kiểm tra mới. Test chỉ cho luồng xác thực và walking skeleton; "Review Focus" và các bước test khác bên dưới là gợi ý. Cổng duyệt mockup được giữ.

**Spec:** `Đặc tả đề tài Nền tảng học trực tuyến.md`; quy ước: `2026-12-01-00-roadmap.md` mục 4.

## Global Constraints

- Node 24, pnpm 9; lấy phiên bản thư viện ổn định, khóa bằng lockfile. TypeScript `strict`, không `any`.
- Giao diện tiếng Việt; font **Be Vietnam Pro** tự host.
- Một accent (teal), nền trung tính, một thang bo góc; chỉ dùng token ngữ nghĩa, không hex trong component. Light mode trước; token sẵn sàng cho dark mode.
- Icon: chỉ Phosphor (đổi icon Lucide mà shadcn sinh ra). Không emoji làm icon.
- Tương phản chữ ≥ 4.5:1; focus nhìn thấy được; vùng chạm ≥ 44px; tôn trọng `prefers-reduced-motion`.
- Kiểm tra ở 375, 768, 1024, 1440px, không cuộn ngang.
- Mỗi màn hình dữ liệu có đủ loading (skeleton), rỗng, lỗi (kèm thử lại), thành công.
- Label đặt trên input, lỗi đặt dưới.
- Chỉ làm màn hình thuộc kịch bản demo.

**Tách code khi:** component có từ hai trách nhiệm; logic dữ liệu lẫn trong JSX (tách hook); phần được dùng từ 2 nơi mới đưa lên `shared`; file trên khoảng 150 dòng phải xem lại. Không tạo wrapper rỗng.

## Review Focus

1. Token hết hạn giữa chừng: về trang đăng nhập, quay lại đúng trang sau khi đăng nhập (Task 4).
2. Bấm gửi hai lần liên tiếp: chỉ một request (Task 6).
3. API lỗi hoặc mất mạng: thông báo rõ, có nút thử lại, không trắng trang (Task 3).
4. Tiêu đề tiếng Việt rất dài ở 375px: không vỡ layout (Task 3).
5. Mở thẳng URL không đủ quyền: trang 403, không nháy nội dung (Task 5).

## Cấu trúc

```
web/src/
  app/        providers, router, layout
  pages/      ghép feature theo route
  features/<ten>/  components/  hooks/  model/  index.ts
  shared/     ui/  lib/  api/ (generated + client)  styles/
```

---

### Task 1: Khung dự án và ranh giới

**Files:** Create: `web/` (Vite `react-ts`), `web/eslint.config.js`, `web/src/{app,pages,features,shared}/`

**Interfaces:** Produces: `pnpm check` = typecheck + lint + test + build; alias `@/`.

- [ ] Tạo project, cấu hình Tailwind v4, Vitest, Testing Library.
- [ ] Cấu hình `eslint-plugin-boundaries`: đúng chiều import; feature không import feature khác; ngoài feature chỉ import qua `index.ts`.
- [ ] Kiểm chứng: tạm import `@/features/x` trong `shared` → `pnpm lint` FAIL; xóa → PASS.
- [ ] Thêm job `web` chạy `pnpm check` vào CI. Commit `chore(web): scaffold app with import boundaries`.

### Task 2: Design system và mockup (có cổng duyệt)

**Files:** Create: `design-system/lms/MASTER.md`, `web/src/shared/styles/tokens.css`

**Interfaces:** Produces: token `--color-{primary,on-primary,background,foreground,card,muted,muted-foreground,border,input,ring,destructive,success,warning}`, thang spacing, radius, chữ.

- [ ] Gọi skill `ui-ux-pro-max`; chạy `--design-system` (`--variance 3 --motion 2 --density 6`), thêm tìm kiếm `ux` cho form, bảng, trạng thái tải và `--stack shadcn`.
- [ ] Viết `MASTER.md`. Điểm xuất phát đã quyết: phong cách Minimalism & Swiss; primary `#0F766E`, chữ trắng; nền trung tính slate; Be Vietnam Pro. Lần chạy thử ngày 01/12/2026 gợi ý font Baloo 2 + Comic Neue (dành cho trẻ em) và accent cam: **không dùng**. Không lấy các gợi ý chưa kiểm tra.
- [ ] Dùng Claude Design làm mockup 6 màn hình: đăng nhập, danh sách khóa, trang học (video + mục lục), làm bài kiểm tra, soạn khóa, báo cáo giảng viên; gồm bản 375px cho trang học và làm bài.
- [ ] **Dừng: người dùng duyệt mockup.** Sửa theo góp ý, cập nhật `MASTER.md`.
- [ ] Viết `tokens.css`; kiểm tra tương phản mọi cặp chữ/nền. Commit `feat(web): add design tokens`.

### Task 3: Component nền và trạng thái

**Files:** Create: `shared/ui/` (button, input, label, form-field, card, dialog, table, skeleton, toast, `empty-state`, `error-state`, `page-header`, `query-boundary`) kèm test cho phần tự viết

**Interfaces (Produces):** `QueryBoundary<T>({query, skeleton, isEmpty, empty, children: (data: T) => ReactNode})`; `ErrorState({message, onRetry})`; `EmptyState({title, description, action?})`.

- [ ] Test `QueryBoundary`: đang tải hiện skeleton; lỗi hiện `role="alert"` và nút "Thử lại" gọi `refetch`; rỗng hiện empty; có dữ liệu gọi `children`.
- [ ] FAIL → cài đặt; thêm component bằng shadcn CLI rồi chỉnh theo token → PASS.
- [ ] Test `FormField`: label gắn với input; lỗi nối bằng `aria-describedby`.
- [ ] Kiểm tra tiêu đề 200 ký tự ở 375px. Commit `feat(web): add base components`.

### Task 4: API client và xác thực

**Files:** Create: `web/orval.config.ts`, `shared/api/http.ts`, `features/auth/` (`LoginForm`, `useLogin`, `useSession`)

**Interfaces:** Consumes: OpenAPI tại `/v3/api-docs` (thêm springdoc 3.2.1 ở backend trong task này), endpoint Identity. Produces: `useSession(): {user, status: 'loading'|'authenticated'|'anonymous', logout()}`.

- [ ] Sinh client; lưu `openapi.json` vào repo, CI kiểm tra client sinh lại không đổi.
- [ ] Test với MSW: đăng nhập sai hiện "Email hoặc mật khẩu không đúng"; 401 giữa phiên xóa session, chuyển `/login?returnTo=…`; `returnTo` chỉ nhận đường dẫn nội bộ.
- [ ] FAIL → cài đặt. Token giữ trong bộ nhớ và `sessionStorage` (để tải lại trang không mất phiên); ghi rủi ro XSS vào ADR; không render HTML thô từ người dùng. `logout` chỉ xóa phía client.
- [ ] PASS. Commit `feat(web): add api client and session`.

### Task 5: App shell và route theo quyền

**Files:** Create: `app/router.tsx`, `app/layout/AppShell.tsx`, `features/auth/components/RequireRole.tsx`, `pages/{Forbidden,NotFound}Page.tsx`

**Interfaces:** Produces: `RequireRole({role: 'ADMIN'|'USER', children})`. Quyền theo khóa do API quyết định; UI hiển thị 403 khi API trả về.

- [ ] Test: anonymous → login; đang tải không render nội dung; user vào route admin → trang 403; route lạ → 404.
- [ ] FAIL → cài đặt: sidebar ở ≥1024px, ngăn kéo ở dưới; mục đang chọn có trạng thái; lazy load theo route → PASS.
- [ ] Commit `feat(web): add app shell and guarded routes`.

### Task 6: Giao diện walking skeleton

**Files:** Create: `features/{course-authoring,learning,course-stats}/`, page tương ứng; `web/e2e/walking-skeleton.spec.ts`

**Interfaces:** Consumes: API Task 8–10 của plan 01; thêm `GET /api/v1/courses` (khóa đã xuất bản) và `GET /api/v1/enrollments/{id}` ở backend, kèm test.

- [ ] Test component: nút gửi bị khóa khi mutation đang chạy; double click chỉ tạo một request.
- [ ] E2E: giảng viên tạo khóa → thêm bài → xuất bản → học viên đăng ký → hoàn thành (thấy 100%) → giảng viên thấy 1 học viên.
- [ ] FAIL → cài đặt theo mockup đã duyệt → `pnpm check` và `pnpm playwright test` PASS.
- [ ] Rà checklist của `ui-ux-pro-max` (`references/quick-reference.md`, mục 1, 2, 5, 8) ở 4 bề rộng. Commit `feat(web): add walking skeleton screens`.

### Task 7: Trang giới thiệu

**Files:** Create: `pages/LandingPage.tsx`, `features/marketing/`

**Interfaces:** Consumes: token, `RequireRole` không cần. Produces: route `/`.

- [ ] Gọi skill `design-taste-frontend`; ghi "Design Read" và 3 dial (đề xuất `DESIGN_VARIANCE 5`, `MOTION_INTENSITY 3`, `VISUAL_DENSITY 3`). Giữ token và font của `MASTER.md`; không thêm hệ thiết kế thứ hai.
- [ ] Dùng ảnh thật hoặc ảnh chụp màn hình sản phẩm; không dựng ảnh giao diện giả bằng `div`, không bịa số liệu.
- [ ] Chạy hết "Final Pre-Flight Check" của skill, mục không áp dụng thì ghi lý do.
- [ ] `pnpm check` PASS. Ưu tiên thấp nhất: trễ tiến độ thì bỏ task này. Commit `feat(web): add landing page`.
