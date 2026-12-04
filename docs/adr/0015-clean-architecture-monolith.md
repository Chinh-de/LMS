# ADR-0015: Monolith theo Clean Architecture, chia package theo tầng

**Trạng thái:** chấp nhận (04/12/2026). Thay ADR-0001, ADR-0004, ADR-0005; sửa ADR-0002, ADR-0003.

**Bối cảnh:** ranh giới module (Spring Modulith, `contracts/` đóng băng, `allowedDependencies`, schema riêng) làm
mỗi thay đổi xuyên nghiệp vụ phải qua issue và chờ chủ module. Với 5 người, một tiến trình và một CSDL, chi phí đó
lớn hơn lợi ích. Nhóm thống nhất giữ Clean Architecture nhưng bỏ ranh giới module.

**Quyết định:**
- Một ứng dụng, package chia theo tầng ở gốc; trong mỗi tầng chia tiếp theo nghiệp vụ:

      com.lms
      ├── kernel/                       kiểu nền thuần Java: AggregateRoot, ngoại lệ, PageQuery, Permission
      ├── domain/<nghiệp vụ>/           entity, value object, luật nghiệp vụ
      ├── application/
      │   ├── usecase/<nghiệp vụ>/      use case và input interface (ADR-0014)
      │   ├── query/<nghiệp vụ>/        truy vấn đọc
      │   ├── port/<nghiệp vụ>/         port ra ngoài (repository, storage, cổng thanh toán)
      │   ├── api/<nghiệp vụ>/          interface và DTO mà nghiệp vụ khác dùng
      │   ├── event/<nghiệp vụ>/        integration event
      │   └── shared/                   UnitOfWork, EventPublisher, IdempotentConsumer, TextGenerator
      ├── infrastructure/<loại>/<nghiệp vụ>/   persistence, storage, notification, security, stub...
      ├── presentation/{rest,event,schedule}/<nghiệp vụ>/
      └── config/                       <Nghiệp vụ>Config: khai báo bean use case (composition root)

- Phụ thuộc hướng vào trong: `presentation`, `infrastructure` → `application` → `domain` → `kernel`. ArchUnit
  (`CleanArchitectureTest`) kiểm tra trong CI. `domain`, `application`, `kernel` không dùng framework.
- Nghiệp vụ dùng nhau qua `application.api` (gọi ngay) hoặc `application.event` (báo việc đã xảy ra). Không còn
  luật cấm phụ thuộc giữa nghiệp vụ, nhưng vẫn không gọi vào `domain` hay `port` của nghiệp vụ khác khi đã có API.
- Giữ Event Publication Registry của Spring Modulith và listener idempotent (ADR-0006 không đổi). Bỏ
  `@ApplicationModule`, `@NamedInterface`, `ModularityTest` và các phụ thuộc Modulith chỉ dùng cho module
  (runtime, actuator, observability, starter-test).
- Một schema `public`. Migration `V202612041200__merge_schemas_into_public.sql` chuyển 23 bảng về `public`, xóa
  schema cũ và đổi `event_type` của publication sang package mới. Migration cũ giữ nguyên để CSDL đang chạy nâng
  cấp được. Từ nay migration đặt tên `V<yyyyMMddHHmm>__<nghiệp vụ>_<việc>.sql`, không tạo schema, được dùng
  foreign key giữa các bảng.

**Phương án khác:**
- Giữ thư mục theo nghiệp vụ, chỉ bỏ ranh giới: ít đổi file nhất, nhưng vẫn là cấu trúc module, không thể hiện
  được tầng ở mức gốc.
- Bỏ event, gọi thẳng trong cùng transaction: phải viết lại ghi danh khi thanh toán, thống kê, thông báo và nhật
  ký quản trị; mất khả năng gửi lại khi listener lỗi.

**Hệ quả:**
- Mọi đường dẫn backend đổi; nhánh đang mở phải rebase và chuyển file theo bảng ở trên. URL, JSON, tên bảng, tên
  listener không đổi.
- Không còn công cụ nào chặn phụ thuộc giữa nghiệp vụ hay phụ thuộc vòng giữa chúng; phải giữ bằng review.
- Được join và foreign key giữa bảng của các nghiệp vụ; báo cáo không bắt buộc dựng bảng đọc từ event.
- Event Publication Registry nhận diện listener theo `id` khai báo trong `@ApplicationModuleListener`, nên đổi
  package không làm mất publication đang chờ.
