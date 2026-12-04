# ADR-0004: Giao tiếp giữa module

**Trạng thái:** bị thay bởi ADR-0015 (04/12/2026); trước đó chấp nhận (01/12/2026)

**Quyết định:** cần trả lời ngay thì gọi interface trong `contracts` (chỉ đọc); báo việc đã xảy ra thì phát integration event. Khi gọi thẳng sẽ tạo vòng, bên cần hỏi khai báo SPI trong `contracts` của mình và bên biết câu trả lời cài đặt. Aggregate chỉ phát domain event; use case chuyển thành integration event.

**Phương án khác:** chỉ dùng event (không trả lời được câu hỏi tức thời); gọi thẳng service (dính chéo).

**Hệ quả:** Spring Modulith làm CI fail khi vượt ranh giới hoặc có vòng. Thêm một bước ánh xạ event.
