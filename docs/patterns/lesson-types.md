# Loại bài học: không dùng Factory Method

**Yêu cầu:** thêm loại bài mới mà không sửa code cũ.

**Đã chọn:** interface `LessonType` (kiểm tra dữ liệu) và registry `LessonTypes` tra theo mã.
Thêm loại mới là thêm một class và một dòng đăng ký; `Course` và use case không đổi.

**Vì sao không dùng Factory Method:** không có cây lớp creator, cũng không có sản phẩm khác lớp cho
từng loại (mọi loại đều là `LessonContent`). Dựng thêm cấp creator chỉ làm code dài hơn.

**Vì sao không dùng Composite:** cây luôn đúng hai cấp Chương, Bài.

**Giới hạn:** giao diện web vẫn cần màn hình nhập và hiển thị riêng cho loại mới.
