# ADR-0002: Clean Architecture trong từng module

> Từ ADR-0015: package chia theo tầng ở gốc thay vì trong từng module; `<Module>Config` chuyển về `config/`.

**Trạng thái:** chấp nhận (01/12/2026)

**Bối cảnh:** cần test quy tắc nghiệp vụ không cần CSDL và thay được công nghệ lưu trữ.

**Quyết định:** phụ thuộc hướng vào trong; `domain` và `application` không dùng framework; use case khai báo bean trong `<Module>Config`. `application` được dùng `contracts` vì đó là kiểu thuần.

**Phương án khác:** layered truyền thống (nghiệp vụ phụ thuộc CSDL).

**Hệ quả:** phải viết mapper giữa JPA entity và domain; đổi lại use case test bằng fake. ArchUnit kiểm tra trong CI.
