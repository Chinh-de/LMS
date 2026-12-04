# ADR-0001: Modular Monolith

**Trạng thái:** bị thay bởi ADR-0015 (04/12/2026); trước đó chấp nhận (01/12/2026)

**Bối cảnh:** 5 người, khoảng 10 tuần, mục tiêu 200 người xem đồng thời. Xử lý video là tải khác biệt nhất.

**Quyết định:** một codebase chia module theo nghiệp vụ; xử lý nền chạy ở tiến trình worker.

**Phương án khác:** microservices (thêm mạng, nhất quán phân tán, triển khai và giám sát nhiều service mà chưa có nhu cầu scale hay triển khai độc lập); monolith không chia module (code dễ dính chéo, khó chia việc).

**Hệ quả:** gọi giữa module là gọi hàm; ranh giới phải được giữ bằng test. Tách M2 chỉ khi cần triển khai, cô lập lỗi hoặc scale độc lập.
