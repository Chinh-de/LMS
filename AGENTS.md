# AGENTS.md: LMS

Hướng dẫn cho agent (Claude Code, Codex, Cursor...) và cho người. `web/` có `AGENTS.md` riêng. Làm một trong bốn
module mới thì đọc `docs/modules/<module>.md`.

## Dự án
Nền tảng học trực tuyến cho đồ án Kiến trúc phần mềm. Monolith theo Clean Architecture, package chia theo tầng
(ADR-0015). Backend Java 21, Spring Boot 4.1 (Spring Modulith chỉ dùng cho event); web React, Vite, Tailwind v4,
shadcn/ui.

Hệ thống 6 module đã chạy đủ (tag `reference-v1`). Nhóm đang thêm 4 module `payment`, `promotion`, `review`,
`flashcard` (04–10/12/2026). Kế hoạch, phân công, lịch: `docs/team/KE-HOACH.md`.

| Cần biết | Ở đâu |
| --- | --- |
| Yêu cầu | `docs/DAC-TA.md`; module mới: `docs/modules/<module>.md` |
| Kiến trúc tổng hợp | `docs/KIEN-TRUC.md`; quyết định ở `docs/adr/` |
| Contract và event giữa module | `docs/contracts/` |
| Pattern đã chọn | `docs/patterns/` |
| REST (đường dẫn, JSON) | `infra/demo/lms.postman_collection.json` |
| Giao diện | `design-system/lms/MASTER.md` |
| Quy trình làm việc của người | `CONTRIBUTING.md` |

## Bản tham chiếu `reference-v1`
Tag `reference-v1` là hệ thống 6 module trước khi thêm module mới (cấu trúc package cũ, trước ADR-0015). Dùng
nghiệp vụ đã có trong code làm mẫu, không chép
nguyên file. Viết theo lát nhỏ (mục "Quy tắc PR"), kèm test, và hiểu từng dòng: nhóm phải bảo vệ code này khi
vấn đáp.

## Lệnh

    docker compose --env-file backend/.env -f infra/docker-compose.yml up -d --wait   # hạ tầng
    (cd backend && ./mvnw verify)              # kiến trúc, unit, tích hợp (cần Docker), độ phủ
    (cd backend && ./mvnw test -Dtest=CourseTest)   # một test
    (cd web && pnpm check)                     # kiểu, lint, test, build; chỉ dùng pnpm
    (cd web && pnpm dev)

## Kiến trúc: luật (CI kiểm tra, trừ mục "review")

Nghiệp vụ: `identity`, `course`, `media`, `learning`, `assessment`, `engagement`, `payment`, `promotion`,
`review`, `flashcard`. Package chia theo tầng ở gốc `com.lms`, mỗi tầng chia tiếp theo nghiệp vụ (ADR-0015):

    kernel/                                   kiểu nền thuần Java
    domain/<nghiệp vụ>/
    application/usecase|query|port/<nghiệp vụ>/
    application/api/<nghiệp vụ>/              interface, DTO nghiệp vụ khác dùng
    application/event/<nghiệp vụ>/            integration event
    application/shared/                       UnitOfWork, EventPublisher, IdempotentConsumer, TextGenerator
    infrastructure/<loại>/<nghiệp vụ>/        persistence, storage, notification, security, stub...
    presentation/rest|event|schedule/<nghiệp vụ>/
    config/<Nghiệp vụ>Config.java             khai báo bean use case

1. `kernel`, `domain`, `application` không import Spring, Jakarta, Hibernate, Jackson.
2. Phụ thuộc hướng vào trong: `presentation`, `infrastructure` → `application` → `domain` → `kernel`;
   `presentation` không gọi `infrastructure`; `application.api` và `application.event` là kiểu thuần.
   Nghiệp vụ khác nên dùng nhau qua `application.api`/`application.event` thay vì gọi vào `domain` hay `port`
   của nhau. (review)
3. Controller chỉ validate, gọi input interface, đổi sang response record của chính nó; không `@Transactional`;
   không trả aggregate hay kiểu của `domain`. (review)
4. Transaction qua `UnitOfWork`; integration event phát qua `EventPublisher` trong cùng transaction.
5. Listener dùng `@ApplicationModuleListener(id = "...")` và idempotent qua `IdempotentConsumer`. (review)
6. Quyền theo khóa kiểm tra trong use case. (review + test)
7. Một schema `public`; migration đặt tên `V<yyyyMMddHHmm>__<nghiệp vụ>_<việc>.sql`, không tạo schema. (review)
8. Mỗi `*UseCase`, `*Query` mà `presentation` gọi có input interface (ADR-0014). Ngoài ra không tạo interface khi
   không có lý do (port ra ngoài, API giữa nghiệp vụ, hoặc từ hai cách làm). Không output boundary, không presenter.
   CI chặn `presentation` phụ thuộc `domain`, `application.port`, `*UseCase`, `*Query`; phần còn lại review.
9. Pattern GoF chỉ dùng khi nghiệp vụ cần; có pattern thì có file `docs/patterns/` kèm trích mã. (review)

Use case mẫu: `application/usecase/learning/EnrollUseCase.java` và interface `Enroll`.

## API dùng chung giữa nghiệp vụ
`application/api/` và `application/event/` đã có không đổi tên, không xóa, không đổi kiểu khi chưa được bên dùng
đồng ý (danh sách ở `docs/contracts/`). API chưa có bản thật thì giữ một stub trong `infrastructure/stub/<nghiệp vụ>/`.

## Quy trình cho agent
1. Bắt đầu từ một issue: `/start-task <số issue>`. Không có issue thì hỏi người dùng.
2. Nhánh `<type>/<issue>-<slug>` từ `origin/main` mới nhất (`feat`, `fix`, `refactor`, `chore`, `docs`, `test`).
3. Test trước, thấy fail, rồi mới viết code. Chạy lệnh kiểm tra của phần đã sửa.
4. Commit theo Conventional Commits, scope là module: `feat(course): sắp xếp lại bài (#12)`.
   Không thêm dòng ghi công AI (`Co-Authored-By`, "Generated with").
5. Trước khi push: chạy lệnh kiểm tra của phần đã sửa. `/lms-review` là tùy chọn.
6. Mở PR theo `.github/pull_request_template.md`, gắn `Closes #<issue>`.

## Quy tắc PR
- Một PR một mục đích; không trộn refactor với tính năng.
- Tối đa **400 dòng thêm vào mã sản phẩm** (không tính test, tài liệu, lockfile, file sinh, dòng xóa; đếm bằng
  `scripts/pr-size.sh`). CI chặn nếu vượt,
  trừ khi có nhãn `size-exception` và lý do trong PR.
- Tính năng lớn tách thành PR nối tiếp: (1) domain + use case + unit test, (2) persistence + migration + IT,
  (3) REST + test controller, (4) web. PR sau đặt base là nhánh PR trước và ghi `Depends on #x`.
- Mỗi PR chỉ chạm một nghiệp vụ (cộng màn hình web của nghiệp vụ đó).

## Không làm
- Không push lên `main`, không `--force`, không `--no-verify`.
- Không chạy `npm` hay `yarn` trong `web/`.
- Không commit `.env`, khóa API, dữ liệu thật.
- Không thêm thư viện mới khi chưa ghi lý do trong PR.
