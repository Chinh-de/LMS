# ADR-0009: Phân quyền RBAC hai lớp

**Trạng thái:** chấp nhận (01/12/2026). Thay mục 3.6 cũ của đặc tả (chỉ có Admin và người dùng thường).

**Bối cảnh:** với hai vai trò Admin và người dùng thường, tài khoản nào cũng tạo được khóa, và web không
phân biệt được giảng viên với học viên. Trợ giảng đọc được ngân hàng câu hỏi (có đáp án) và báo cáo.

**Quyết định:**

- Lớp 1, hệ thống: mỗi tài khoản một vai trò, mỗi vai trò một tập `Permission` cố định trong code.

| Vai trò | Quyền |
|---|---|
| `ADMIN` | `USER_MANAGE`, `CATEGORY_MANAGE` |
| `INSTRUCTOR` | `COURSE_CREATE` |
| `STUDENT` | `COURSE_ENROLL` |

- Lớp 2, trong từng khóa: thành viên khóa có `CoursePermission`.

| Tư cách | Quyền |
|---|---|
| Giảng viên | `COURSE_MANAGE`, `SUBMISSION_GRADE`, `DISCUSSION_MODERATE`, `REPORT_VIEW` |
| Trợ giảng | `SUBMISSION_GRADE`, `DISCUSSION_MODERATE` |

- Giảng viên của khóa phải là tài khoản `INSTRUCTOR`. Trợ giảng là tài khoản học viên hoặc giảng viên.
  Người phụ trách khóa không đăng ký học chính khóa đó.
- Use case kiểm tra quyền (qua contract `UserPermissions` và tư cách thành viên). Server trả danh sách quyền
  trong `/auth/me` và cây khóa; web chỉ dựa vào danh sách này để hiện menu và tab.
- Tự đăng ký luôn tạo tài khoản `STUDENT`. Vai trò khác do admin cấp.

**Phương án khác:** bảng vai trò và quyền cấu hình được trong CSDL. Chưa có yêu cầu tạo vai trò mới lúc
chạy, nên thêm bảng và màn hình quản trị chỉ tăng chỗ sai.

**Hệ quả:**

- Thêm quyền hay vai trò phải sửa code và triển khai lại.
- Migration `V202612012600` đọc `course.course_members` một lần để chuyển tài khoản cũ. Đây là ngoại lệ
  của quy tắc không đọc chéo schema.
- Hạ vai trò một giảng viên chặn họ tạo khóa mới, nhưng họ vẫn quản lý khóa đang phụ trách cho đến khi
  bị gỡ khỏi khóa.
- Đăng ký báo "email đã có tài khoản" nên dò được email nào tồn tại. Chưa có xác minh email và giới hạn tần suất.

**Bổ sung:** quyền của vai trò hệ thống chỉnh được, xem ADR-0012.
