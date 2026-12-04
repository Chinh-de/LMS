---
name: new-usecase
description: Dựng một use case backend mới trong dự án LMS theo mẫu đăng ký khóa học (ADR-0014) - test trước, input interface, Command/Result là record, transaction qua UnitOfWork, event qua EventPublisher, kiểm quyền trong use case, đăng ký bean trong config/<Nghiệp vụ>Config. Dùng khi thêm hành vi nghiệp vụ mới ở tầng application.
---

# /new-usecase <nghiệp vụ> <TênUseCase>

Đọc mẫu trước: `backend/src/main/java/com/lms/application/usecase/learning/Enroll.java`, `EnrollUseCase.java` và test
trong `backend/src/test/java/com/lms/application/usecase/learning`. Nghiệp vụ mới: đọc `docs/modules/<nghiệp vụ>.md`.
Cấu trúc package theo tầng: `AGENTS.md`, ADR-0015.

## Hình dạng
- Interface `application/usecase/<nghiệp vụ>/<Việc>.java` với `execute(Command)`; `Command`, `Result` là `record` trong interface,
  không chứa kiểu của `domain`. Class `<Việc>UseCase` cài đặt, cùng thư mục. Chức năng chỉ đọc: tương tự ở `application/query/<nghiệp vụ>/`.
- Controller chỉ biết interface và trả response record của chính nó. Không output boundary, không presenter.
- Phụ thuộc qua constructor: port trong `application/port/<nghiệp vụ>/`, API của nghiệp vụ khác trong `application/api/`,
  `UnitOfWork`, `EventPublisher`, `Clock`. Không annotation Spring; không import Spring/Jakarta/Jackson.
- Thân: `unitOfWork.execute(() -> { tải aggregate; kiểm quyền; gọi phương thức domain; lưu; phát event; trả Result })`.
- Id người dùng đi trong `Command` (controller lấy từ `CurrentUserProvider`). Use case kiểm quyền bằng
  `UserPermissions` và query thành viên khóa, ném `ForbiddenException`; không tìm thấy thì
  `NotFoundException`; vi phạm luật nghiệp vụ thì `DomainException(code, message tiếng Việt)`.
- Bất biến nằm trong aggregate (`domain/<nghiệp vụ>/`), không trong use case.
- Đăng ký bean trong `config/<Nghiệp vụ>Config.java`, kiểu trả về là interface.

## Thứ tự
1. Viết unit test ở `backend/src/test/java/com/lms/application/usecase/<nghiệp vụ>/` dùng fake (repository trong bộ nhớ, fake
   của API nghiệp vụ khác, `Clock.fixed`). Mỗi tiêu chí chấp nhận một test, gồm ca không có quyền.
2. Chạy test, thấy fail đúng lý do.
3. Viết use case và phần domain tối thiểu cho test xanh.
4. `./mvnw -q test -Dtest=<Tên>UseCaseTest` rồi `./mvnw -q verify -DskipITs` (nhanh) trước khi sang PR persistence.
