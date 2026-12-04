# ADR-0014: Input interface cho use case, không output boundary và presenter

**Trạng thái:** chấp nhận (04/12/2026), bổ sung ADR-0002

## Bối cảnh
Nhóm muốn các tầng dễ nhận ra khi đọc code mà không phải viết quá nhiều file.

## Quyết định
- Mỗi class `*UseCase` hoặc `*Query` mà `presentation` gọi có một interface tên theo hành động, cùng thư mục:
  `Enroll` được `EnrollUseCase` cài đặt. `Command`, `Result` là record trong interface, không chứa kiểu của `domain`.
- Không output boundary, không presenter: use case trả bằng `return`.
- Controller, listener, bộ hẹn giờ nằm ở `presentation`, chỉ gọi interface; controller trả response record của chính nó.
- Class dùng chung và class đã cài một contract không cần thêm interface.
- Giữ tên thư mục cũ; `contracts/`, URL và JSON không đổi.

## Phương án khác
Sơ đồ đầy đủ có output boundary và presenter (đã thử với đăng ký khóa học): quá nhiều file so với một kiểu đầu ra. Không có input interface: ít file hơn nhưng khó nhận ra cổng vào.

## Hệ quả
- Nhiều interface chỉ có một cài đặt.
- Đầu ra gắn với giá trị trả về; thêm kiểu đầu ra khác thì controller tự đổi.
- Sáu module cũ đã chuyển xong (04/12/2026); ArchUnit chặn `presentation` phụ thuộc `domain`, `application.port`
  và class `*UseCase`, `*Query` (kể cả số nhiều).
