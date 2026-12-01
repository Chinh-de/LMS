# ADR-0010: Nhật ký quản trị ghi qua integration event

**Trạng thái:** chấp nhận (01/12/2026).

**Bối cảnh:** cần biết ai đã tạo tài khoản, đổi vai trò, khóa tài khoản, tạo hay xóa danh mục.

**Quyết định:** identity và course phát event trong cùng transaction với thay đổi. Engagement nghe và
ghi bảng `engagement.audit_entries` chỉ thêm. Nội dung là câu đã viết sẵn tại thời điểm xảy ra.

**Phương án khác:**

- Identity tự ghi vào bảng nhật ký: course phải gọi ngược identity, hoặc mỗi module có nhật ký riêng.
- Filter ghi mọi request tới `/admin`: ghi cả request thất bại hoặc không đổi gì, và không có giá trị cũ.

**Hệ quả:** thêm loại thao tác cần thêm một event và một listener. Nhật ký xuất hiện trễ một chút vì
listener chạy sau commit; event chưa xử lý xong được gửi lại (ADR-0006). Người có quyền ghi CSDL vẫn
sửa được bảng, nên đây không phải nhật ký chống giả mạo. Đăng nhập không được ghi.
