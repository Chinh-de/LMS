---
name: new-usecase
description: Dựng một use case backend mới trong dự án LMS theo mẫu đăng ký khóa học (ADR-0014) - test trước, boundary và interactor, transaction qua UnitOfWork, event qua EventPublisher, kiểm quyền trong use case, đăng ký bean trong <Module>Config. Dùng khi thêm hành vi nghiệp vụ mới ở tầng application.
---

# /new-usecase <module> <TênUseCase>

Đọc mẫu trước: `docs/adr/0014-clean-architecture-day-du.md`,
`backend/src/main/java/com/lms/learning/application/usecase/EnrollInteractor.java` và `application/port/in/`.
Module mới: đọc `docs/modules/<module>.md`.

## Hình dạng
- `application/port/in/`: `<Việc>InputBoundary` với `execute(<Việc>RequestData, <Việc>OutputBoundary)`;
  `RequestData`, `ResponseData` là `record`. Việc không trả dữ liệu thì không có output boundary.
- `application/usecase/<Việc>Interactor` cài đặt input boundary. Phụ thuộc qua constructor: port trong
  `application/port/out/`, query của module khác trong `contracts/`, `UnitOfWork`, `EventPublisher`, `Clock`.
  Không annotation Spring; không import Spring/Jakarta/Jackson.
- Thân: `unitOfWork.execute(() -> { tải aggregate; kiểm quyền; gọi domain; lưu; phát event })`, rồi
  `output.present(...)` sau transaction.
- Kiểm quyền trong interactor, ném `ForbiddenException`; không tìm thấy thì `NotFoundException`; vi phạm luật
  nghiệp vụ thì `DomainException(code, message tiếng Việt)`.
- Bất biến nằm trong aggregate (`domain/`).
- `presentation/`: controller, `request/`, `presenter/` (tạo mới mỗi request), `response/`.
- Đăng ký bean trong `<Module>Config.java`, kiểu trả về là input boundary.
- Chức năng chỉ đọc theo cùng khuôn, không cần `UnitOfWork` nếu chỉ một truy vấn.
- Listener và bộ hẹn giờ nằm ở `presentation/`, gọi input boundary.
- Cài đặt contract hoặc SPI cho module khác: `application/provider/`, không thêm boundary.

## Thứ tự
1. Viết unit test ở `backend/src/test/java/com/lms/<module>/application/` dùng fake (repository trong bộ nhớ, fake
   của contract, `Clock.fixed`). Mỗi tiêu chí chấp nhận một test, gồm ca không có quyền.
2. Chạy test, thấy fail đúng lý do.
3. Viết interactor và phần domain tối thiểu cho test xanh.
4. `./mvnw -q test -Dtest=<Việc>InteractorTest` rồi `./mvnw -q verify -DskipITs` (nhanh) trước khi sang PR persistence.
