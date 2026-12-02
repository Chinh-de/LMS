# Quy tắc cho dự án LMS

Đặc tả: `Đặc tả đề tài Nền tảng học trực tuyến.md`. Plan: `docs/superpowers/plans/`. Quyết định: `docs/adr/`.
Trọng tâm kiến trúc là backend; frontend cần gọn, tách code khi cần.
Frontend: Tailwind v4 và shadcn/ui, theo `design-system/lms/MASTER.md`; không emoji.
Web chỉ dùng pnpm; không chạy npm hay yarn trong `web/`.

## Tổ chức một module backend (`backend/src/main/java/com/lms/<module>/`)

- `contracts/`: query, SPI, integration event, DTO. Phần duy nhất module khác được dùng.
- `domain/`: entity, value object, policy. Java thuần, chỉ dùng `shared/kernel`.
- `application/`: `usecase/` (mỗi file một use case), `port/`, `query/`. Được dùng `contracts`.
- `infrastructure/`: JPA entity + mapper, adapter, security.
- `presentation/`: `rest/`, `event/`.
- `<Module>Config.java`: khai báo bean use case.

## Luật (CI kiểm tra, trừ mục "review")

1. `domain`, `application` không import Spring, Jakarta, Hibernate, Jackson.
2. `presentation` không gọi `infrastructure`; không phụ thuộc vòng; `allowedDependencies` khai báo ở `package-info.java`.
3. Controller chỉ validate, gọi use case, map response; không `@Transactional`; không trả aggregate. (review)
4. Transaction qua `UnitOfWork`; integration event phát qua `EventPublisher` trong cùng transaction.
5. Listener dùng `@ApplicationModuleListener(id = "...")` và phải idempotent qua `IdempotentConsumer`. (review)
6. Quyền theo khóa kiểm tra trong use case. (review + test)
7. Mỗi module một schema; không join hay FK chéo schema. (review)
8. Không tạo interface khi không có lý do. (review)

Use case mẫu: `learning/application/usecase/CompleteLessonUseCase.java`.

## Design pattern

Chỉ dùng pattern GoF khi nghiệp vụ thật sự cần và phù hợp; không ép đủ số.
Tiêu chí: roadmap mục 3. Chỉ pattern được dùng mới có file trong `docs/patterns/`, kèm trích mã.

## Hoàn thành một việc

Viết test trước; `cd backend && ./mvnw verify` và `cd web && pnpm check` đều xanh.
Đổi `contracts` cần bên dùng review; đổi quyết định kiến trúc cần ADR.
Không commit file `.env`. Commit không kèm dòng ghi công AI.
