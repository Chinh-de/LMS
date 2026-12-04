# ADR-0003: Spring Boot 4.1.x

**Trạng thái:** chấp nhận (01/12/2026)

**Bối cảnh:** cần công cụ kiểm tra ranh giới module và lưu event cùng transaction.

**Quyết định:** Java 21, Spring Boot 4.1.3, Spring Modulith 2.1.1. Từ ADR-0015 chỉ dùng Event Publication
Registry của Spring Modulith; ranh giới module bỏ.

**Phương án khác:** NestJS (tự viết outbox, kiểm tra ranh giới bằng công cụ ngoài); Spring Boot 4.2.0 (Initializr chưa cho phép starter JobRunr).

**Hệ quả:** Boot 4 dùng Jackson 3 và đổi nhiều package; ví dụ cho Boot 3 có thể không chạy.
