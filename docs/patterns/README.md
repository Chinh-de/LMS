# Design pattern: dùng và không dùng

Chỉ dùng pattern GoF khi nghiệp vụ thật sự cần; số lượng là kết quả, không phải mục tiêu. Bảng ứng viên ban đầu ở
mục 4 của đặc tả; bảng dưới là kết quả sau khi cài đặt.

## Đang dùng

| Pattern | Chỗ dùng | Chi tiết |
| --- | --- | --- |
| Observer | Integration event giữa module | [observer.md](observer.md) |
| Strategy | Cách chấm bài | [scoring-strategy.md](scoring-strategy.md) |
| Strategy | Kênh thông báo | [notification-channel.md](notification-channel.md) |
| Strategy | Định dạng báo cáo | [report-renderer.md](report-renderer.md) |
| Adapter | Object storage | [media-storage-adapter.md](media-storage-adapter.md) |
| Adapter | Nhà cung cấp AI | [ai-provider-adapter.md](ai-provider-adapter.md) |
| Prototype (dạng đơn giản) | Nhân bản khóa | [prototype-course-copy.md](prototype-course-copy.md) |

## Đã xét và không dùng

| Pattern | Lý do ngắn | Chi tiết |
| --- | --- | --- |
| Factory Method | Registry loại bài là đủ | [lesson-types.md](lesson-types.md) |
| Composite | Cây luôn đúng hai cấp | [lesson-types.md](lesson-types.md) |
| Abstract Factory | Không có họ sản phẩm | [report-renderer.md](report-renderer.md) |
| Template Method | Chỉ video cần xử lý | [media-processing.md](media-processing.md) |
| Bridge | Loại thông báo chỉ khác nội dung | [notification-channel.md](notification-channel.md) |
| Singleton | Dùng bean Spring | [singleton.md](singleton.md) |
| Builder | Không có dựng nhiều bước | [builder.md](builder.md) |
| Decorator | Chỉ là thêm dữ liệu | [decorator.md](decorator.md) |
| Facade | Không có phối hợp nhiều thành phần ở bên gọi | [facade.md](facade.md) |
| Flyweight | Chưa đo thấy áp lực bộ nhớ | [flyweight.md](flyweight.md) |
| Proxy | Không có lớp chen cùng interface | [proxy.md](proxy.md) |
| Chain of Responsibility | Hai điều kiện | [chain-of-responsibility.md](chain-of-responsibility.md) |
| Command | Lịch sử điểm là đủ | [command.md](command.md) |
| Iterator | Collection chuẩn | [iterator.md](iterator.md) |
| Mediator | Không có tương tác chéo | [mediator.md](mediator.md) |
| Memento | Lưu dữ liệu là đủ | [memento.md](memento.md) |
| State | Ít trạng thái | [state.md](state.md) |
| Visitor | Cây nhỏ, ít phép tính | [visitor.md](visitor.md) |

## Câu hỏi so sánh hay gặp

| Cặp | Khác nhau, gắn với dự án |
| --- | --- |
| Strategy và State | Strategy do cấu hình chọn thuật toán (cách chấm); State để đối tượng tự đổi hành vi theo trạng thái, ở đây không cần |
| Adapter và Bridge | Adapter đổi giao diện có sẵn của bên ngoài (S3, Gemini); Bridge tách hai trục cùng phát triển ngay từ thiết kế |
| Decorator và Proxy | Cùng bọc một đối tượng cùng interface; Decorator thêm hành vi, Proxy kiểm soát truy cập |
| Factory Method và Abstract Factory | Một sản phẩm qua phương thức của lớp con, so với một họ sản phẩm đi cùng nhau |
| Facade và Mediator | Facade đơn giản hóa lời gọi một chiều; Mediator điều phối các đối tượng nói chuyện hai chiều |
| Command và Memento | Command đóng gói thao tác; Memento chụp trạng thái |
| Observer cổ điển và integration event | Ở đây giao nhận sau commit, có lưu để gửi lại, nên consumer phải idempotent |
