# Tài liệu kiến trúc phần mềm: Nền tảng học trực tuyến

Tài liệu tổng hợp. Chi tiết từng quyết định ở `adr/`, từng pattern ở `patterns/`, sơ đồ ở `architecture/`.

## 1. Bài toán và thuộc tính chất lượng

Hệ thống học trực tuyến cỡ nhỏ: khóa học, video, kiểm tra, bài tập, hỏi đáp, báo cáo. Nhóm 5 người.

| Thuộc tính | Yêu cầu | Chiến thuật | Bằng chứng |
| --- | --- | --- | --- |
| Tính module | Module không truy cập nội bộ của nhau, không phụ thuộc vòng | `contracts`, `allowedDependencies`, schema riêng | `ModularityTest`, `CleanArchitectureTest` chạy trong CI |
| Dễ mở rộng | Thêm loại bài, cách chấm, kênh báo, nơi lưu mà ít sửa mã cũ | Port, Strategy, Adapter, registry | Mục 7 |
| Hiệu năng | API p95 dưới 300 ms khi đang chuyển mã; 200 người xem | Worker riêng, HLS, byte video không qua API | `../infra/loadtest/KET-QUA.md`: p95 20 ms, 200 luồng không giật (một máy, loopback) |
| Tin cậy | Không mất event, việc dở được làm lại | Outbox, consumer idempotent, lease của hàng đợi | `EventReliabilityIT`, `../infra/smoke/kill_worker.py` |
| Bảo mật | Link video có hạn, đáp án không xuống trình duyệt, phân quyền hai lớp | Token HMAC, link ký S3, kiểm quyền trong use case | Test tích hợp về quyền (`RbacIT`, `RolePermissionIT`, ...) |
| Kiểm thử được | Phủ dòng domain và application từ 70% | Lõi Java thuần, test bằng fake | JaCoCo chặn build nếu thấp hơn |

## 2. Phong cách kiến trúc

**Modular Monolith**, bên trong mỗi module theo **Clean Architecture** (ADR-0001, 0002).

| Phương án đã cân nhắc | Vì sao không chọn |
| --- | --- |
| Microservices | Thêm mạng, nhất quán phân tán, vận hành nhiều service khi chưa cần scale độc lập |
| Monolith không chia module | Mã dễ dính chéo, khó chia việc |
| Phân lớp truyền thống | Nghiệp vụ phụ thuộc cơ sở dữ liệu, khó test |

Một file JAR chạy thành hai tiến trình: `api` phục vụ REST, `worker` chuyển mã video, gửi lại event, gửi email,
tự nộp bài hết giờ và nhắc hạn.

## 3. Sơ đồ

| Sơ đồ | Ảnh |
| --- | --- |
| C4 mức 1, Context | ![Context](architecture/out/context.svg) |
| C4 mức 2, Container | ![Container](architecture/out/container.svg) |
| C4 mức 3, Component | ![Component](architecture/out/component.svg) |
| Triển khai | ![Deployment](architecture/out/deployment.svg) |
| Upload và chuyển mã video | ![Upload](architecture/out/sequence-upload-video.svg) |
| Làm và nộp bài kiểm tra | ![Nộp bài](architecture/out/sequence-submit-quiz.svg) |
| Xem video bằng link có hạn | ![Xem video](architecture/out/sequence-watch-video.svg) |

## 4. Module

| Module | Trách nhiệm | Được phụ thuộc |
| --- | --- | --- |
| identity | Tài khoản, đăng nhập, vai trò, quyền | shared |
| course | Khóa, chương, bài, thành viên, danh mục, môn | media, identity |
| media | Upload, chuyển mã, link phát | identity |
| learning | Đăng ký, tiến độ, mở bài, chứng chỉ | course, media, assessment, payment, identity |
| assessment | Câu hỏi, kiểm tra, bài tập, chấm điểm | course, media, identity |
| engagement | Hỏi đáp, thông báo, báo cáo, nhật ký | identity, media, course, assessment, learning |
| payment | Giá khóa, đơn hàng, cổng thanh toán | course, identity |
| promotion | Mã giảm giá | payment, course, identity |
| review | Đánh giá khóa | learning, course, identity |
| flashcard | Bộ thẻ, ôn ngắt quãng | learning, course, identity |
| shared | Kernel và hạ tầng chung | (mọi module dùng được) |

Chỉ phụ thuộc vào phần `contracts` của module khác.

### Tầng trong một module
    presentation ──► application ──► domain
    infrastructure ─┘ (cài đặt port của application)
    contracts: phần duy nhất module khác nhìn thấy

`domain` và `application` không import Spring, Jakarta, Hibernate hay Jackson.

Một luồng (đăng ký khóa học):

    EnrollmentController ──► «Enroll» ◄── EnrollUseCase ──► Enrollment
                                               │
                                     «EnrollmentRepository» ◄── JpaEnrollmentRepository

## 5. Giao tiếp và dữ liệu

- **Cần trả lời ngay:** gọi query trong `contracts`. Khi gọi thẳng sẽ tạo vòng thì đảo phụ thuộc bằng SPI,
  ví dụ `CourseStudents` do assessment khai báo, learning cài đặt (ADR-0004).
- **Báo việc đã xảy ra:** integration event, ghi cùng transaction với dữ liệu (Event Publication Registry),
  giao ít nhất một lần, consumer ghi `(event_id, consumer)` để không xử lý hai lần (ADR-0006).
- **Transaction:** qua port `UnitOfWork`.
- **Dữ liệu:** mỗi module một schema PostgreSQL, tham chiếu chéo chỉ bằng ID (ADR-0005). Join chéo schema
  không bị test bắt, phải kiểm khi review.

## 6. Mối quan tâm xuyên suốt

| Chủ đề | Cách làm |
| --- | --- |
| Xác thực | JWT 30 phút; trạng thái tài khoản và dấu mật khẩu đọc từ CSDL mỗi request |
| Phân quyền | Vai trò hệ thống (chỉnh được, ADR-0012) và vai trò trong khóa (ADR-0009); web chỉ ẩn hiện theo quyền server trả về |
| Video | Upload thẳng vào storage; chuyển HLS 720p và 360p; phát bằng playlist ký sẵn (ADR-0008) |
| Việc nền | Hàng đợi trên PostgreSQL với `skip locked` và lease (ADR-0007) |
| Kiểm tra kiến trúc | Spring Modulith và ArchUnit trong CI |
| AI tùy chọn | Một port, hai adapter, tắt khi không có khóa; không gửi tên, email, đáp án (ADR-0011) |

## 7. Design pattern

Nguyên tắc: chỉ dùng pattern GoF khi có vấn đề thật mà cách đơn giản hơn không đủ. Giải thích kèm mã ở
[`patterns/README.md`](patterns/README.md).

| Pattern | Vấn đề | Trong mã |
| --- | --- | --- |
| Observer | Nơi phát sự kiện không được biết nơi nhận | integration event và `@ApplicationModuleListener` |
| Strategy | Cách chấm, kênh thông báo, định dạng báo cáo đổi lúc chạy | `ScoringStrategy`, `NotificationChannel`, `ReportRenderer` |
| Adapter | SDK và API bên ngoài khác giao diện mình cần | `S3MediaStorage`, `ClaudeClient`, `GeminiClient` |
| Prototype (dạng đơn giản) | Nhân bản khóa cho học kỳ mới | `Course.copy` |

Pattern kiến trúc, không thuộc GoF: Ports and Adapters, Repository, Unit of Work, Outbox, Idempotent Consumer,
bảng đọc (projection) cho thống kê, registry loại bài.

## 8. Quyết định kiến trúc

| ADR | Quyết định |
| --- | --- |
| 0001 | Modular Monolith |
| 0002 | Clean Architecture trong từng module |
| 0003 | Java 21, Spring Boot 4.1, Spring Modulith |
| 0004 | Giao tiếp giữa module |
| 0005 | Mỗi module một schema |
| 0006 | Event tin cậy |
| 0007 | Hàng đợi video trên PostgreSQL |
| 0008 | Phát video bằng playlist ký sẵn |
| 0009 | RBAC hai lớp |
| 0010 | Nhật ký quản trị qua event |
| 0011 | Tính năng AI sau một port |
| 0012 | Quản trị viên chỉnh quyền vai trò |
| 0013 | Thêm payment, promotion, review, flashcard thành module riêng |
| 0014 | Input interface cho use case, không output boundary và presenter |

## 9. Kiểm chứng

    cd backend && ./mvnw verify    # kiến trúc, unit, tích hợp (Testcontainers), độ phủ
    cd web && pnpm check           # kiểu, ranh giới thư mục (ESLint), test, build

## 10. Hạn chế và nợ kỹ thuật

- Đo tải trên một máy, chưa qua mạng thật.
- Join chéo schema chỉ chặn bằng review.
- Event không bảo đảm thứ tự; email có thể gửi lặp.
- Hạn mức AI nằm trong bộ nhớ từng tiến trình.
- Tổng quan giảng viên tải số liệu từng khóa một; đủ cho vài chục khóa.
- Người có link video còn hạn vẫn chia sẻ hoặc tải được video.
