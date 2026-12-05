# Design pattern đã dùng

Chỉ ghi các pattern GoF có trong mã. Mỗi file nêu vấn đề, vai trò và đoạn mã trích nguyên văn.

| Pattern | Nhóm | Module | Chỗ dùng |
| --- | --- | --- | --- |
| [Observer](observer.md) | Behavioral | learning, engagement và các module phát event | Integration event giữa module |
| [Strategy](scoring-strategy.md) | Behavioral | assessment | Cách chấm bài kiểm tra |
| [Strategy](lesson-type-strategy.md) | Behavioral | course | Quy tắc dữ liệu theo loại bài |
| [Strategy](lesson-completion-strategy.md) | Behavioral | learning | Luật hoàn thành bài theo loại bài |
| [Strategy](notification-channel.md) | Behavioral | engagement | Kênh gửi thông báo |
| [Strategy](report-renderer.md) | Behavioral | engagement | Định dạng báo cáo |
| [Adapter](media-storage-adapter.md) | Structural | media | Object storage |
| [Adapter](ai-provider-adapter.md) | Structural | shared | Nhà cung cấp AI |
| [Chain of Responsibility](publication-chain.md) | Behavioral | course | Điều kiện trước khi công khai khóa |
| [Prototype, dạng đơn giản](prototype-course-copy.md) | Creational | course | Nhân bản khóa |
