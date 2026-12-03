---
name: new-usecase
description: Dựng một use case backend mới trong dự án LMS theo mẫu CompleteLessonUseCase - test trước, Command/Result là record, transaction qua UnitOfWork, event qua EventPublisher, kiểm quyền trong use case, đăng ký bean trong <Module>Config. Dùng khi thêm hành vi nghiệp vụ mới ở tầng application.
---

# /new-usecase <module> <TênUseCase>

Đọc mẫu trước: `git show reference-v1:backend/src/main/java/com/lms/learning/application/usecase/CompleteLessonUseCase.java`
và test của nó (`git ls-tree -r --name-only reference-v1 -- backend/src/test/java/com/lms/learning`).

## Hình dạng
- File `backend/src/main/java/com/lms/<module>/application/usecase/<Tên>UseCase.java`, một class, một phương thức
  `execute(Command)`; `Command` và `Result` là `record` lồng trong use case (hoặc trong interface nếu có lý do có
  interface: controller hay module khác gọi qua nó).
- Phụ thuộc qua constructor: port trong `application/port/`, query của module khác trong `contracts/`,
  `UnitOfWork`, `EventPublisher`, `Clock`. Không annotation Spring; không import Spring/Jakarta/Jackson.
- Thân: `unitOfWork.execute(() -> { tải aggregate; kiểm quyền; gọi phương thức domain; lưu; phát event; trả Result })`.
- Kiểm quyền bằng `CurrentUser` và query thành viên khóa, ném `ForbiddenException`; không tìm thấy thì
  `NotFoundException`; vi phạm luật nghiệp vụ thì `DomainException(code, message tiếng Việt)`.
- Bất biến nằm trong aggregate (`domain/`), không trong use case.
- Đăng ký bean trong `<Module>Config.java`.

## Thứ tự
1. Viết unit test ở `backend/src/test/java/com/lms/<module>/application/` dùng fake (repository trong bộ nhớ, fake
   của contract, `Clock.fixed`). Mỗi tiêu chí chấp nhận một test, gồm ca không có quyền.
2. Chạy test, thấy fail đúng lý do.
3. Viết use case và phần domain tối thiểu cho test xanh.
4. `./mvnw -q test -Dtest=<Tên>UseCaseTest` rồi `./mvnw -q verify -DskipITs` (nhanh) trước khi sang PR persistence.
