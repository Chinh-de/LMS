# Đặc tả yêu cầu phần mềm (SRS): Nền tảng học trực tuyến

| Mục | Nội dung |
| --- | --- |
| Phiên bản | 2.0 (bản nháp chờ nhóm duyệt) |
| Ngày | 04/12/2026 |
| Môn học | Kiến trúc phần mềm |
| Nhóm | 5 thành viên |
| Cấu trúc tham khảo | IEEE 830 / ISO/IEC/IEEE 29148, rút gọn |

## Lịch sử thay đổi
| Phiên bản | Ngày | Thay đổi |
| --- | --- | --- |
| 1.0 | 30/11/2026 | Đặc tả đề tài ban đầu, 6 module |
| 2.0 | 04/12/2026 | Trình bày theo SRS; thêm payment, promotion, review, flashcard (ADR-0013) |

## 1. Giới thiệu

### 1.1. Mục đích
Tài liệu nêu yêu cầu chức năng, phi chức năng, ràng buộc và cách kiểm chứng của hệ thống. Người đọc: thành viên
nhóm, người review và giảng viên chấm đồ án.

### 1.2. Phạm vi
Nền tảng học trực tuyến cỡ nhỏ: giảng viên soạn khóa học gồm video, bài đọc, tài liệu và bài kiểm tra; học viên mua
hoặc đăng ký khóa, học theo lộ trình, làm bài, ôn thẻ, đánh giá khóa và nhận chứng chỉ.

**Ngoài phạm vi:** livestream, ứng dụng mobile, gợi ý khóa học bằng AI, nhúng Vimeo, phụ đề, thumbnail tự động, lộ
trình gồm nhiều khóa, ghi chú theo mốc video, import câu hỏi từ Excel, phúc khảo, chống gian lận chuyển tab, tag và
tìm kiếm nâng cao, quên mật khẩu, hoàn tiền, chia doanh thu cho giảng viên, thanh toán bằng tiền thật.

### 1.3. Thuật ngữ
| Thuật ngữ | Nghĩa |
| --- | --- |
| Khóa, chương, bài | Cây nội dung ba cấp |
| Đăng ký (enrollment) | Quan hệ học viên đang học một khóa, giữ tiến độ |
| Asset | File đã tải lên: video, ảnh, PDF |
| Contract | Phần công khai của module: query, SPI, integration event |
| SPI | Interface do bên cần hỏi khai báo, bên biết câu trả lời cài đặt |
| Integration event | Sự kiện phát giữa module, giao ít nhất một lần |
| Idempotent | Xử lý lặp lại không đổi kết quả |
| MoSCoW | M: bắt buộc, S: nên có, C: có thể |

### 1.4. Tài liệu liên quan
`docs/KIEN-TRUC.md` (kiến trúc), `docs/adr/` (quyết định), `docs/architecture/` (sơ đồ C4, triển khai, sequence),
`docs/contracts/` (contract, event), `docs/patterns/` (design pattern đã dùng), `docs/modules/` (đặc tả chi tiết bốn
module mới), `docs/team/KE-HOACH.md` (phân công, lịch), `infra/demo/lms.postman_collection.json` (REST).

## 2. Mô tả tổng quan

### 2.1. Bối cảnh
```mermaid
flowchart LR
  HV[Học viên] --> LMS
  GV[Giảng viên, trợ giảng] --> LMS
  AD[Quản trị viên] --> LMS
  LMS --> S3[(Object storage S3)]
  LMS --> MAIL[Máy chủ email]
  LMS --> PAY[Cổng thanh toán<br/>giả lập, Stripe test]
  LMS --> AI[Nhà cung cấp AI<br/>tùy chọn]
  HV --> YT[YouTube]
```

### 2.2. Tác nhân
| Tác nhân | Mô tả | Quyền hệ thống mặc định |
| --- | --- | --- |
| Khách | Chưa đăng nhập: xem danh mục, giới thiệu khóa, giá, đánh giá | không |
| Học viên | Đăng ký, mua và học khóa | `COURSE_ENROLL` |
| Giảng viên | Soạn và vận hành khóa của mình | `COURSE_CREATE` |
| Trợ giảng | Thành viên khóa: chấm bài, trả lời hỏi đáp | theo khóa |
| Quản trị viên | Tài khoản, vai trò, danh mục, mã giảm giá, kiểm duyệt | `USER_MANAGE`, `CATEGORY_MANAGE`, `PROMOTION_MANAGE`, `REVIEW_MODERATE` |
| Cổng thanh toán | Hệ thống ngoài gọi webhook | xác thực bằng chữ ký |
| Worker | Tiến trình nền: chuyển mã, tự nộp bài, nhắc hạn | nội bộ |

Quyền trong khóa (cố định): giảng viên của khóa có `COURSE_MANAGE`, `SUBMISSION_GRADE`, `DISCUSSION_MODERATE`,
`REPORT_VIEW`; trợ giảng có `SUBMISSION_GRADE`, `DISCUSSION_MODERATE`.

### 2.3. Use case tổng quát
```mermaid
flowchart LR
  K[Khách] --- U1([Xem danh mục và giới thiệu khóa])
  HV[Học viên] --- U2([Mua hoặc đăng ký khóa])
  HV --- U3([Học bài, theo dõi tiến độ])
  HV --- U4([Làm bài kiểm tra, nộp bài tập])
  HV --- U5([Ôn flashcard])
  HV --- U6([Đánh giá khóa])
  GV[Giảng viên] --- U7([Soạn khóa, tải video, đặt giá])
  GV --- U8([Soạn đề, chấm bài])
  GV --- U9([Xem báo cáo])
  TG[Trợ giảng] --- U10([Chấm bài, trả lời hỏi đáp])
  AD[Quản trị viên] --- U11([Quản trị tài khoản, vai trò, danh mục])
  AD --- U12([Quản lý mã giảm giá, kiểm duyệt đánh giá])
```

### 2.4. Môi trường vận hành
Backend Java 21, Spring Boot 4.1, Spring Modulith (event); PostgreSQL, Redis, object storage tương thích S3 (MinIO), FFmpeg
trong worker; web React, Vite, Tailwind v4, shadcn/ui; chạy bằng Docker Compose. Trình duyệt hiện đại.

### 2.5. Ràng buộc thiết kế
- C-1: Monolith theo Clean Architecture, package chia theo tầng (ADR-0015, 0002).
- C-2: Một schema PostgreSQL `public` (ADR-0015).
- C-3: Nghiệp vụ dùng nhau qua `application/api` và `application/event` (ADR-0015).
- C-4: Một codebase, một JAR, hai profile `api` và `worker`.
- C-5: Design pattern GoF chỉ dùng khi nghiệp vụ cần; pattern đã dùng ghi ở `docs/patterns/`.
- C-6: Không dùng Kubernetes, message broker ngoài, Elasticsearch.

### 2.6. Giả định và phụ thuộc
- A-1: Thanh toán chỉ chạy cổng giả lập hoặc chế độ test; không xử lý tiền thật.
- A-2: Tính năng AI tắt khi không có API key.
- A-3: Video YouTube không được bảo vệ bằng link có hạn.

## 3. Yêu cầu chức năng

Cột **TT** (trạng thái): `Có` đã cài đặt; `Chưa` đang chờ phát triển.

### 3.1. Identity (M0)
| Mã | Yêu cầu | Ưu tiên | TT |
| --- | --- | --- | --- |
| FR-ID-01 | Học viên tự đăng ký; mật khẩu 8-128 ký tự | M | Có |
| FR-ID-02 | Đăng nhập cấp JWT hạn 30 phút; chặn sau 5 lần thử sai trong cửa sổ 15 phút | M | Có |
| FR-ID-03 | Xem, đổi hồ sơ và mật khẩu; đổi hoặc đặt lại mật khẩu làm token cũ hết hiệu lực | S | Có |
| FR-ID-04 | Quản trị viên tạo, lọc, khóa, mở, đổi vai trò, đặt lại mật khẩu tài khoản | M | Có |
| FR-ID-05 | Quản trị viên chỉnh quyền của vai trò hệ thống, trừ quyền quản lý người dùng (ADR-0012) | S | Có |

### 3.2. Khóa học và nội dung (M1)
| Mã | Yêu cầu | Ưu tiên | TT |
| --- | --- | --- | --- |
| FR-CO-01 | Soạn cây khóa, chương, bài; sắp xếp lại thứ tự | M | Có |
| FR-CO-02 | Bốn loại bài: video, bài đọc Markdown, tài liệu, bài kiểm tra | M | Có |
| FR-CO-03 | Tài liệu đính kèm và hạn mở bài | M | Có |
| FR-CO-04 | Xuất bản, ẩn khóa; trang giới thiệu có mô tả, ảnh bìa, mục lục, không lộ nội dung bài | M | Có |
| FR-CO-05 | Thành viên khóa: giảng viên, trợ giảng | M | Có |
| FR-CO-06 | Danh mục, môn học; tìm và lọc khóa đã xuất bản | S | Có |
| FR-CO-07 | Mã lớp để giới hạn đăng ký | S | Có |
| FR-CO-08 | Nhân bản khóa, dùng lại file media | S | Có |

### 3.3. Video và media (M2)
| Mã | Yêu cầu | Ưu tiên | TT |
| --- | --- | --- | --- |
| FR-ME-01 | Tải thẳng lên storage bằng link có hạn; video MP4 tối đa 2 GB (multipart cho file lớn), PDF 50 MB, ảnh 10 MB | M | Có |
| FR-ME-02 | Worker chuyển video sang HLS 720p và 360p, không phóng to video nhỏ hơn | M | Có |
| FR-ME-03 | Chuyển mã lỗi được thử tối đa 3 lần rồi `FAILED`; người dùng yêu cầu thử lại | M | Có |
| FR-ME-04 | Phát video bằng playlist ký, hạn 4 giờ; chỉ người có quyền xem được cấp (ADR-0008) | M | Có |
| FR-ME-05 | Bài video dùng YouTube | M | Có |

### 3.4. Học tập và tiến độ (M3)
| Mã | Yêu cầu | Ưu tiên | TT |
| --- | --- | --- | --- |
| FR-LE-01 | Đăng ký khóa miễn phí hoặc bằng mã lớp; hủy đăng ký vẫn giữ tiến độ | M | Có |
| FR-LE-02 | Bài video hoàn thành khi hợp các đoạn đã xem đạt 80% | M | Có |
| FR-LE-03 | Mở bài theo hạn mở và bài trước đã hoàn thành; đạt bài kiểm tra thì hoàn thành bài tương ứng | M | Có |
| FR-LE-04 | Lưu vị trí xem; tính phần trăm hoàn thành; người đã xong không tụt dưới 100% | M | Có |
| FR-LE-05 | Cấp chứng chỉ PDF khi hoàn thành khóa | S | Có |
| FR-LE-06 | Khóa trả phí chỉ đăng ký được khi đã thanh toán; thanh toán thành công thì tự ghi danh | M | Có (chờ payment thật) |

### 3.5. Kiểm tra và đánh giá (M4)
| Mã | Yêu cầu | Ưu tiên | TT |
| --- | --- | --- | --- |
| FR-AS-01 | Ngân hàng câu hỏi bốn loại, phân theo chủ đề và độ khó | M | Có |
| FR-AS-02 | Sinh đề theo ma trận, đảo câu | M | Có |
| FR-AS-03 | Làm bài có giờ, tự lưu theo revision, tự nộp khi hết giờ (ân hạn 5 giây) | M | Có |
| FR-AS-04 | Chấm tự động: đúng hết hoặc từng phần; điểm khóa lấy cao nhất, lần cuối hoặc trung bình | M | Có |
| FR-AS-05 | Bài tập tự luận: tối đa 10.000 ký tự và 5 file, nộp lại đến hạn khi chưa chấm; thang 1-1000 | M | Có |
| FR-AS-06 | Chấm, nhận xét, gia hạn, hoàn tác lần sửa điểm gần nhất | M | Có |
| FR-AS-07 | Nhắc học viên chưa nộp khi còn dưới 24 giờ | C | Có |

### 3.6. Tương tác, thông báo, báo cáo (M5)
| Mã | Yêu cầu | Ưu tiên | TT |
| --- | --- | --- | --- |
| FR-EN-01 | Hỏi đáp theo bài; hộp việc gộp mọi khóa của người dạy | M | Có |
| FR-EN-02 | Thông báo trong app và email, gửi lỗi thì thử lại tối đa 5 lần | M | Có |
| FR-EN-03 | Thống kê khóa; xuất báo cáo PDF, Excel | M | Có |
| FR-EN-04 | Tổng quan giảng viên, quản trị; nhật ký thao tác quản trị | S | Có |

### 3.7. Module mới (chi tiết luật, API, dữ liệu, tiêu chí ở `docs/modules/`)
| Mã | Yêu cầu | Ưu tiên | TT |
| --- | --- | --- | --- |
| FR-PA-01 | Người quản lý khóa đặt giá VND | M | Chưa |
| FR-PA-02 | Tạo đơn, thanh toán qua cổng, xem lịch sử đơn | M | Chưa |
| FR-PA-03 | Chỉ ghi nhận thanh toán từ webhook đúng chữ ký, đúng số tiền, một lần | M | Chưa |
| FR-PA-04 | Cổng Stripe chế độ test, sau cùng một port với cổng giả lập | C | Chưa |
| FR-PR-01 | Tạo, tắt mã giảm theo phần trăm hoặc số tiền, có hạn, giới hạn lượt, phạm vi khóa | S | Chưa |
| FR-PR-02 | Áp mã khi tạo đơn; ghi một lượt dùng khi thanh toán thành công | S | Chưa |
| FR-RE-01 | Người đang học chấm 1-5 sao và nhận xét, mỗi người một đánh giá mỗi khóa | M | Chưa |
| FR-RE-02 | Khách xem điểm trung bình và đánh giá; quản trị viên ẩn đánh giá vi phạm | M | Chưa |
| FR-FC-01 | Người quản lý khóa soạn bộ thẻ | M | Chưa |
| FR-FC-02 | Người học ôn thẻ đến hạn theo Leitner 5 hộp | M | Chưa |
| FR-FC-03 | AI soạn thẻ nháp, người soạn duyệt rồi mới lưu | C | Chưa |

### 3.8. AI (tùy chọn)
| Mã | Yêu cầu | Ưu tiên | TT |
| --- | --- | --- | --- |
| FR-AI-01 | Soạn câu hỏi nháp (tối đa 10 câu mỗi lần), tóm tắt bài, nhận xét bài làm, nhận xét báo cáo | C | Có |
| FR-AI-02 | Không gửi tên, email, đáp án; giới hạn 20 yêu cầu mỗi giờ mỗi người | M khi bật AI | Có |

## 4. Đặc tả use case chính

### UC-01: Mua khóa học
| Mục | Nội dung |
| --- | --- |
| Tác nhân | Học viên, cổng thanh toán |
| Tiền điều kiện | Đã đăng nhập; khóa đã xuất bản, có giá; chưa mua |
| Luồng chính | 1. Chọn mua. 2. Nhập mã giảm giá (tùy chọn). 3. Hệ thống tạo đơn `PENDING`. 4. Chuyển sang cổng. 5. Cổng gọi webhook. 6. Hệ thống kiểm chữ ký, ghi `PAID`, phát `PaymentSucceeded`. 7. learning ghi danh. |
| Ngoại lệ | 2a. Mã không hợp lệ: từ chối tạo đơn. 5a. Thất bại: đơn `FAILED`. 5b. Sai chữ ký: từ chối. 5c. Gọi lặp: không xử lý lại. |
| Hậu điều kiện | Có đơn `PAID`; học viên đã được ghi danh (nhất quán cuối cùng) |
| Yêu cầu | FR-PA-02, FR-PA-03, FR-PR-02, FR-LE-06 |

### UC-02: Tải và phát video
| Mục | Nội dung |
| --- | --- |
| Tác nhân | Giảng viên, worker, học viên |
| Tiền điều kiện | Giảng viên quản lý khóa |
| Luồng chính | 1. Xin link tải. 2. Tải thẳng lên storage. 3. Xác nhận; hệ thống kiểm file và xếp hàng. 4. Worker chuyển mã, ghi HLS, đánh dấu `READY`. 5. Học viên xin phát; hệ thống kiểm quyền và cấp playlist ký. |
| Ngoại lệ | 3a. File sai loại hoặc quá cỡ: từ chối. 4a. Worker chết: job được nhận lại khi hết lease 2 giờ. 4b. Lỗi 3 lần: `FAILED`. 5a. Không có quyền hoặc token hết hạn: từ chối. |
| Yêu cầu | FR-ME-01 đến FR-ME-04 |

### UC-03: Làm bài kiểm tra
| Mục | Nội dung |
| --- | --- |
| Tác nhân | Học viên |
| Tiền điều kiện | Đang học khóa; bài chứa đề đã mở |
| Luồng chính | 1. Bắt đầu; hệ thống chốt đề và hạn giờ. 2. Trả lời; tự lưu kèm revision. 3. Nộp. 4. Chấm, phát `QuizGraded`. 5. learning cập nhật tiến độ. |
| Ngoại lệ | 2a. Bản lưu cũ đến muộn: bỏ qua. 2b. Mất mạng: tải lại, làm tiếp từ bản đã lưu. 3a. Hết giờ: worker tự nộp. 3b. Nộp lặp: chấm một lần. |
| Bảo mật | Đáp án không gửi xuống trình duyệt |
| Yêu cầu | FR-AS-02 đến FR-AS-04, FR-LE-03 |

### UC-04: Học bài và hoàn thành khóa
| Mục | Nội dung |
| --- | --- |
| Tác nhân | Học viên |
| Tiền điều kiện | Đã đăng ký khóa |
| Luồng chính | 1. Mở bài đang mở. 2. Xem; gửi đoạn đã xem. 3. Đạt điều kiện thì hoàn thành, phát `LessonCompleted`. 4. Bài cuối: phát `CourseCompleted`, tải được chứng chỉ. |
| Ngoại lệ | 1a. Bài đang khóa: từ chối kèm lý do. 3a. Hai yêu cầu đồng thời: optimistic locking, thử lại tối đa 3 lần. |
| Yêu cầu | FR-LE-02 đến FR-LE-05 |

### UC-05: Đánh giá khóa
| Mục | Nội dung |
| --- | --- |
| Tác nhân | Học viên, quản trị viên |
| Tiền điều kiện | Đang học khóa |
| Luồng chính | 1. Gửi số sao và nhận xét. 2. Hệ thống ghi mới hoặc ghi đè. 3. Điểm trung bình cập nhật. |
| Ngoại lệ | 1a. Không học khóa: từ chối. Quản trị viên ẩn đánh giá: không còn tính vào trung bình. |
| Yêu cầu | FR-RE-01, FR-RE-02 |

## 5. Yêu cầu phi chức năng

| Mã | Thuộc tính | Yêu cầu đo được | Cách kiểm chứng |
| --- | --- | --- | --- |
| NFR-01 | Hiệu năng | API (trừ upload) p95 dưới 300 ms, kể cả khi worker đang chuyển mã | k6, `infra/loadtest/` |
| NFR-02 | Tải video | 200 người xem đồng thời không giật (khoảng 600 Mbps ở 3 Mbps mỗi người) | k6, ghi cấu hình máy đo |
| NFR-03 | Bảo mật phát video | Link không token, sai token, hết hạn bị từ chối; bucket riêng tư | `PlaybackUseCasesTest`, `HmacPlaybackTokensTest` |
| NFR-04 | Phân quyền | Kiểm tra ở use case theo hai lớp (ADR-0009) | `RbacIT`, `CourseMembersApiIT` |
| NFR-05 | Bảo mật thanh toán | Webhook phải có chữ ký hợp lệ; khóa bí mật chỉ ở biến môi trường | Test của payment |
| NFR-06 | Tin cậy | Event không mất khi tiến trình dừng; consumer idempotent | `EventReliabilityIT`, `infra/smoke/kill_worker.py` |
| NFR-07 | Toàn vẹn | Cập nhật đồng thời không mất dữ liệu | `CompleteLessonIT` |
| NFR-08 | Tách tầng | CI fail khi sai hướng phụ thuộc giữa tầng | `CleanArchitectureTest` |
| NFR-09 | Dễ mở rộng | Thêm cách chấm, kênh thông báo, cổng thanh toán bằng thêm code, không sửa use case | Review diff |
| NFR-10 | Kiểm thử | Độ phủ `domain` và `application` từ 70% | JaCoCo trong `./mvnw verify` |
| NFR-11 | Khả dụng giao diện | Theo `design-system/lms/MASTER.md`; dùng được bằng bàn phím | `pnpm check`, review |

NFR-01 và NFR-02 phải đo lại sau khi thêm module mới.

## 6. Thiết kế mức cao

### 6.1. Kiến trúc và phụ thuộc giữa nghiệp vụ
Mũi tên `A --> B`: A dùng API của B. Mọi nghiệp vụ dùng identity và kernel (không vẽ).
```mermaid
flowchart LR
  engagement --> course & media & learning & assessment
  learning --> course & media & assessment & payment
  assessment --> course & media
  course --> media
  payment --> course
  promotion --> payment & course
  review --> learning & course
  flashcard --> learning & course
```

### 6.2. Giao tiếp
| Nhu cầu | Cách |
| --- | --- |
| Cần trả lời ngay | Gọi đồng bộ qua query hoặc SPI, chỉ đọc |
| Báo việc đã xảy ra | Integration event, ghi cùng transaction (outbox), giao ít nhất một lần |

Danh sách contract và event: `docs/contracts/`.

### 6.3. Tầng (ADR-0015)
| Tầng | Được dùng |
| --- | --- |
| `kernel` | Không phụ thuộc gì trong `com.lms` |
| `domain` | `domain`, `kernel` |
| `application` | `domain`, `application`, `kernel` |
| `presentation` | `presentation`, input interface của `application`, `application.api`, `application.event`, `kernel`; không gọi `infrastructure` |
| `infrastructure` | `application`, `domain`, `kernel` |
| `application.api`, `application.event` | Chỉ kiểu dữ liệu và interface thuần |
| `config` | Mọi tầng (composition root) |

`domain` và `application` không dùng framework. Use case quản lý transaction qua `UnitOfWork`, được gọi qua input
interface (ADR-0014). `presentation` không phụ thuộc `domain`
và `application.port` (ArchUnit kiểm).

### 6.4. Dữ liệu
Một schema `public`. Bảng theo nghiệp vụ:

| Nghiệp vụ | Thực thể chính |
| --- | --- |
| identity | tài khoản, quyền vai trò |
| course | khóa, chương, bài, thành viên, danh mục |
| media | asset, hàng đợi xử lý |
| learning | đăng ký, bài đã hoàn thành, đoạn đã xem |
| assessment | câu hỏi, đề, lượt làm, bài tập, bài nộp, lịch sử điểm |
| engagement | bài hỏi đáp, thông báo, thống kê, nhật ký |
| payment | giá khóa, đơn hàng |
| promotion | mã giảm giá, lượt dùng |
| review | đánh giá |
| flashcard | bộ thẻ, thẻ, trạng thái ôn |

Được dùng foreign key giữa bảng của các nghiệp vụ.

### 6.5. Trạng thái chính
```mermaid
stateDiagram-v2
  direction LR
  state "Asset" as A {
    [*] --> PENDING_UPLOAD
    PENDING_UPLOAD --> PROCESSING
    PROCESSING --> READY
    PROCESSING --> FAILED
    FAILED --> PROCESSING : thử lại
  }
```
```mermaid
stateDiagram-v2
  direction LR
  [*] --> PENDING : tạo đơn
  PENDING --> PAID : webhook thành công
  PENDING --> FAILED : webhook thất bại
  PENDING --> EXPIRED : quá 30 phút
  EXPIRED --> PAID : tiền về muộn
```

### 6.6. Luồng mua khóa
```mermaid
sequenceDiagram
  actor HV as Học viên
  participant P as payment
  participant G as Cổng thanh toán
  participant L as learning
  participant PR as promotion
  HV->>P: Tạo đơn (khóa, mã)
  P->>PR: DiscountPolicy.discountFor
  P-->>HV: Địa chỉ thanh toán
  HV->>G: Thanh toán
  G->>P: Webhook có chữ ký
  P->>P: Ghi PAID + event (một transaction)
  P--)L: PaymentSucceeded
  P--)PR: PaymentSucceeded
  L->>L: Ghi danh (idempotent)
```

## 7. Giao diện ngoài
| Giao diện | Mô tả |
| --- | --- |
| Web | React; chỉ dựng màn hình trong kịch bản demo |
| REST | Tiền tố `/api/v1`, JSON, xác thực `Authorization: Bearer <JWT>` |
| Object storage | API tương thích S3; trình duyệt tải và đọc bằng URL ký |
| Email | SMTP; môi trường dev dùng Mailpit |
| Thanh toán | Chuyển hướng sang cổng; webhook `POST /api/v1/payments/webhooks/{gateway}` |
| AI | HTTP tới Claude hoặc Gemini, sau port `TextGenerator` (ADR-0011) |

## 8. Kiểm chứng và truy vết

### 8.1. Chiến lược kiểm thử
| Mức | Công cụ | Phạm vi |
| --- | --- | --- |
| Unit | JUnit 5, AssertJ | domain, use case với fake |
| Tích hợp | Testcontainers, MockMvc | persistence, REST, event |
| Kiến trúc | ArchUnit | hướng phụ thuộc giữa tầng |
| Đầu cuối | `WalkingSkeletonIT`, Playwright | luồng xuyên module |
| Tải, chịu lỗi | k6, `kill_worker.py` | NFR-01, 02, 06 |

### 8.2. Ma trận truy vết
| Yêu cầu | Module | Test chính |
| --- | --- | --- |
| FR-ID-* | identity | `LoginUseCaseTest`, `IdentityApiIT`, `RbacIT`, `RolePermissionIT`, `AccountAndHistoryIT` |
| FR-CO-* | course | `CourseAuthoringTest`, `CourseCopyTest`, `CourseApiIT`, `CourseMembersApiIT`, `CourseSettingsApiIT`, `PublicCatalogIT` |
| FR-ME-* | media | `UploadUseCasesTest`, `ProcessVideoUseCaseTest`, `PlaybackUseCasesTest`, `MediaUploadApiIT`, `MultipartUploadIT`, `VideoProcessingIT` |
| FR-LE-01 đến 05 | learning | `EnrollmentTest`, `VideoWatchTest`, `LearningPathRulesTest`, `LearningPathIT`, `CompleteLessonIT` |
| FR-LE-06 | learning | `LearningUseCaseTest`, `PaidEnrollmentIT` |
| FR-AS-* | assessment | `QuestionTest`, `QuizGenerationTest`, `AttemptTest`, `SubmissionTest`, `QuizAttemptIT`, `AssignmentIT`, `AssignmentReminderIT` |
| FR-EN-* | engagement | `CourseReportTest`, `CourseReportIT`, `DiscussionIT`, `NotificationIT`, `OverviewAndAuditIT`, `StaffInboxIT` |
| FR-AI-* | shared và module dùng | `AiFeaturesIT`, `GeminiClientTest` |
| FR-PA, PR, RE, FC | module mới | viết cùng module, theo `docs/modules/` |

### 8.3. Tiêu chí nghiệm thu
1. Mọi yêu cầu mức M đạt, có test.
2. `./mvnw verify` và `pnpm check` xanh.
3. Kịch bản demo chạy được trên web: soạn khóa, đặt giá, tải video; học viên áp mã, mua, học, làm bài, ôn thẻ,
   đánh giá, nhận chứng chỉ.
4. Tắt worker giữa chừng rồi bật lại, dữ liệu vẫn đúng.

## 9. Rủi ro
| Rủi ro | Ảnh hưởng | Giảm thiểu |
| --- | --- | --- |
| Bốn module mới không kịp 09/12 | Demo thiếu chức năng | Cắt theo thứ tự: AI soạn thẻ, Stripe, promotion |
| Cổng thanh toán ngoài lỗi khi demo | Không mua được | Giữ cổng giả lập |
| Cổng giả lập bật nhầm ngoài demo | Mua không trả tiền | Mặc định tắt, chỉ bật ở profile dev, demo |
| Vượt giới hạn lượt dùng mã khi nhiều đơn cùng chờ | Giảm giá quá số lượt | Chấp nhận ở bản này |
| Xung đột file chung khi 5 người làm | Trễ merge | PR nhỏ, một module; khung dựng sẵn |
