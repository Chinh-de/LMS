# ADR-0012: Quản trị viên chỉnh được quyền của vai trò hệ thống

**Trạng thái:** chấp nhận (02/12/2026). Bổ sung ADR-0009.

**Bối cảnh:** quyền của ba vai trò hệ thống nằm cứng trong mã; cần trang quản lý phân quyền.

**Quyết định:** vai trò và danh sách quyền vẫn cố định trong mã. Bảng `identity.role_permissions` chỉ lưu
chỗ khác mặc định; `RolePolicy` ghép hai phần mỗi lần kiểm tra, nên thay đổi có hiệu lực ngay. Quyền
`USER_MANAGE` không chỉnh được. Quyền theo khóa (giảng viên, trợ giảng) chỉ hiển thị.

**Phương án khác:** cho tạo vai trò mới và quyền tùy ý (phải đổi kiểu vai trò, token, giao diện theo
vai trò; vượt nhu cầu). Lưu toàn bộ ma trận trong CSDL (phải seed và đồng bộ khi thêm quyền mới).

**Hệ quả:** mỗi lần kiểm quyền thêm một truy vấn nhỏ. Thu `COURSE_CREATE` không gỡ người đó khỏi các
khóa đang dạy; chỉ chặn tạo khóa mới và gán làm giảng viên.
