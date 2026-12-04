# ADR-0005: Mỗi module một schema

**Trạng thái:** bị thay bởi ADR-0015 (04/12/2026); trước đó chấp nhận (01/12/2026)

**Quyết định:** mỗi module sở hữu một schema PostgreSQL; chỉ tham chiếu chéo bằng ID. Flyway quản lý schema, Hibernate chỉ `validate`.

**Hệ quả:** không có toàn vẹn tham chiếu chéo module; báo cáo phải dựng bảng đọc từ event. Join chéo schema trong SQL không bị test bắt, phải review. Bảng `event_publication` của Modulith nằm ở schema mặc định.
