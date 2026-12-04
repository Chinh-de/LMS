# AGENTS.md: LMS

Hướng dẫn cho agent (Claude Code, Codex, Cursor...) và cho người. `web/` có `AGENTS.md` riêng. Làm một trong bốn
module mới thì đọc `docs/modules/<module>.md`.

## Dự án
Nền tảng học trực tuyến cho đồ án Kiến trúc phần mềm. Modular Monolith; trong mỗi module là Clean Architecture.
Backend Java 21, Spring Boot 4.1, Spring Modulith; web React, Vite, Tailwind v4, shadcn/ui.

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
Tag `reference-v1` là hệ thống 6 module trước khi thêm module mới. Dùng module cũ trong code làm mẫu, không chép
nguyên file. Viết theo lát nhỏ (mục "Quy tắc PR"), kèm test, và hiểu từng dòng: nhóm phải bảo vệ code này khi
vấn đáp.

## Lệnh

    docker compose --env-file backend/.env -f infra/docker-compose.yml up -d --wait   # hạ tầng
    (cd backend && ./mvnw verify)              # kiến trúc, unit, tích hợp (cần Docker), độ phủ
    (cd backend && ./mvnw test -Dtest=CourseTest)   # một test
    (cd web && pnpm check)                     # kiểu, lint, test, build; chỉ dùng pnpm
    (cd web && pnpm dev)

## Kiến trúc: luật (CI kiểm tra, trừ mục "review")

Module: `identity`, `course`, `media`, `learning`, `assessment`, `engagement`, `payment`, `promotion`,
`review`, `flashcard`, cộng `shared`.
Mỗi module: `contracts/`, `domain/`, `application/` (`port/in/`, `port/out/`, `usecase/`), `infrastructure/`,
`presentation/` (`controller/`, `request/`, `presenter/`, `response/`, `event/`); cài đặt contract cho module khác ở
`application/provider/`, `<Module>Config.java` (ADR-0014).
Sáu module cũ đang chuyển dần; chỗ còn `rest/`, `query/`, `*UseCase` là kiểu cũ, không chép cho code mới.

1. `domain`, `application` không import Spring, Jakarta, Hibernate, Jackson.
2. Module khác chỉ dùng `contracts/` của nhau; `allowedDependencies` ở `package-info.java`; không phụ thuộc vòng;
   `presentation` không gọi `infrastructure`.
3. Controller chỉ validate, gọi input boundary, trả view model của presenter; không `@Transactional`; không trả aggregate. (review)
4. Transaction qua `UnitOfWork`; integration event phát qua `EventPublisher` trong cùng transaction.
5. Listener dùng `@ApplicationModuleListener(id = "...")` và idempotent qua `IdempotentConsumer`. (review)
6. Quyền theo khóa kiểm tra trong use case. (review + test)
7. Mỗi module một schema; không join hay FK chéo schema; migration đặt tên `V<yyyyMMddHHmm>__<module>_<việc>.sql`. (review)
8. Mỗi chức năng có input boundary, interactor, output boundary (nếu trả dữ liệu) và presenter. Ngoài boundary,
   không tạo interface khi không có lý do (port ra ngoài, SPI giữa module, hoặc từ hai cách làm). (review)
9. Pattern GoF chỉ dùng khi nghiệp vụ cần; có pattern thì có file `docs/patterns/` kèm trích mã. (review)

Chức năng mẫu: đăng ký khóa học, từ `learning/presentation/controller/EnrollmentController.java` đến
`learning/application/usecase/EnrollInteractor.java`. Trong controller đó chỉ phương thức `enroll` là mẫu; hai
phương thức còn lại chưa chuyển.

## Contract đóng băng
`contracts/` đã có không đổi tên, không xóa, không đổi kiểu. Chỉ được **thêm**, qua issue `contract-change` và được
bên dùng duyệt. Contract chưa có bản thật thì module cài đặt giữ một stub trong `infrastructure/stub/`. Không sửa
module của người khác: mở issue cho chủ module.

## Quy trình cho agent
1. Bắt đầu từ một issue: `/start-task <số issue>`. Không có issue thì hỏi người dùng.
2. Nhánh `<type>/<issue>-<slug>` từ `origin/main` mới nhất (`feat`, `fix`, `refactor`, `chore`, `docs`, `test`).
3. Test trước, thấy fail, rồi mới viết code. Chạy lệnh kiểm tra của phần đã sửa.
4. Commit theo Conventional Commits, scope là module: `feat(course): sắp xếp lại bài (#12)`.
   Không thêm dòng ghi công AI (`Co-Authored-By`, "Generated with").
5. Trước khi push: `/lms-review`. Hook chặn push nếu HEAD chưa được review.
6. Mở PR theo `.github/pull_request_template.md`, gắn `Closes #<issue>`.

## Quy tắc PR
- Một PR một mục đích; không trộn refactor với tính năng.
- Tối đa **400 dòng thêm vào mã sản phẩm** (không tính test, tài liệu, lockfile, file sinh, dòng xóa; đếm bằng
  `scripts/pr-size.sh`). CI chặn nếu vượt,
  trừ khi có nhãn `size-exception` và lý do trong PR.
- Tính năng lớn tách thành PR nối tiếp: (1) domain + use case + unit test, (2) persistence + migration + IT,
  (3) REST + test controller, (4) web. PR sau đặt base là nhánh PR trước và ghi `Depends on #x`.
- Mỗi PR chỉ chạm một module (cộng màn hình web của module đó).

## Không làm
- Không push lên `main`, không `--force`, không `--no-verify`.
- Không chạy `npm` hay `yarn` trong `web/`.
- Không commit `.env`, khóa API, dữ liệu thật.
- Không thêm thư viện mới khi chưa ghi lý do trong PR.
