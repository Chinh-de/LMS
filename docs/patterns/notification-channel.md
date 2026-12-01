# Strategy: kênh gửi thông báo

**Vấn đề:** cùng một thông báo được gửi qua nhiều kênh, bật tắt theo cấu hình, và sẽ có thể thêm kênh (ví dụ đẩy lên điện thoại) mà không sửa nơi phát thông báo.

**Cài đặt:** port `engagement/application/port/NotificationChannel` với `InAppChannel` và `EmailChannel`. `NotifyUseCase` gửi qua mọi kênh có tên trong `lms.notifications.channels`.

**Ranh giới:** kênh chỉ ghi cơ sở dữ liệu trong transaction của event. Email đi qua bảng hàng chờ `engagement.email_outbox` và được worker gửi sau, thử tối đa 5 lần.

**Không dùng Bridge:** các loại thông báo chỉ khác nội dung chữ, không có phân cấp thứ hai.
