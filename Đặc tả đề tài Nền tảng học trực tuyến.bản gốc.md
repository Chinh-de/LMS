# Đặc tả đề tài: Nền tảng học trực tuyến

Nov 30, 2026 · @chinhde

## 1. Tổng quan

Nhóm 5 người xây dựng nền tảng học trực tuyến kiểu Coursera hoặc Udemy thu nhỏ: giảng viên tạo khóa học gồm video, bài đọc, tài liệu và bài kiểm tra; học viên đăng ký, học theo lộ trình, làm bài, nhận chứng chỉ. Kiến trúc là Clean Architecture kết hợp Modular Monolith, áp dụng đủ 22 design pattern GoF.

**Mục tiêu môn học:** chứng minh được việc chọn kiến trúc có lý do, và mỗi pattern giải quyết một vấn đề cụ thể của nghiệp vụ.

**Trọng tâm: nghiệp vụ, kiến trúc, design pattern và backend.** Đây là phần nhóm tự thiết kế và bảo vệ khi vấn đáp. Ngoài code nghiệp vụ, công sức dồn vào test, tài liệu API và các vấn đề backend như transaction, xử lý đồng thời, cache, xử lý nền.

**Phạm vi:**

- Có: quản lý khóa học nhiều cấp, nhiều loại bài học; upload và phát video; theo dõi tiến độ, mở khóa bài theo điều kiện; bài kiểm tra và bài tập; hỏi đáp theo bài học; thông báo; báo cáo cho giảng viên.
- Không làm: thanh toán, bán khóa học (đăng ký miễn phí hoặc bằng mã lớp), livestream, ứng dụng mobile, gợi ý khóa học bằng AI.

**Actor:**

| Actor        | Việc chính                                                                                              |
| ------------ | --------------------------------------------------------------------------------------------------------- |
| Admin        | Quản lý người dùng, danh mục, duyệt khóa học                                                     |
| Giảng viên | Tạo khóa học, upload video, soạn bài kiểm tra, chấm bài tập, trả lời hỏi đáp, xem báo cáo |
| Trợ giảng  | Chấm bài tập, trả lời hỏi đáp trong khóa được phân công                                     |
| Học viên   | Đăng ký khóa, xem bài, làm bài kiểm tra, nộp bài tập, hỏi đáp, nhận chứng chỉ            |

## 2. Yêu cầu

Hệ thống gồm 5 module. Mỗi module chia hai mức: **MVP** bắt buộc phải xong để demo, và **Mở rộng** chỉ làm nếu còn thời gian. Cách chia này giúp nhóm không bị ôm quá nhiều việc.

**Yêu cầu chức năng:**

| Module                                   | MVP (bắt buộc)                                                                                                                                                                                                                     | Mở rộng (nếu còn thời gian)                                                                                        |
| ---------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------- |
| M1. Khóa học và nội dung             | Tạo khóa học theo cây Khóa → Chương → Bài; 4 loại bài: video, bài đọc (rich text), tài liệu tải về, bài kiểm tra; API sắp xếp lại thứ tự bài; xuất bản/ẩn khóa                                        | Nhân bản khóa sang học kỳ mới; danh mục, tag, tìm kiếm; duyệt khóa học bởi admin                           |
| M2. Video và media                      | Upload video, ảnh, PDF; chuyển video sang HLS nhiều độ phân giải; phát video hỗ trợ tua (HTTP range, HLS); link xem có hạn, chỉ người đã đăng ký mới xem được                                                | Nhúng video YouTube/Vimeo; phụ đề .vtt; ảnh thumbnail tự động                                                   |
| M3. Học tập và tiến độ             | Đăng ký khóa (miễn phí hoặc bằng mã lớp); đánh dấu hoàn thành bài; lưu vị trí xem video để xem tiếp; % hoàn thành khóa; mở khóa bài theo điều kiện (xem đủ 80% video, đạt bài kiểm tra trước) | Cấp chứng chỉ PDF khi hoàn thành; lộ trình học gồm nhiều khóa; ghi chú cá nhân theo mốc thời gian video |
| M4. Kiểm tra và đánh giá            | Ngân hàng câu hỏi 4 loại; sinh đề theo ma trận, đảo câu; làm bài có giờ, tự lưu; chấm tự động theo nhiều cách; bài tập tự luận nộp file, giảng viên chấm và nhận xét                               | Import câu hỏi từ Excel; phúc khảo; chống gian lận cơ bản (chuyển tab)                                        |
| M5. Tương tác, thông báo, báo cáo | Hỏi đáp theo từng bài học; thông báo trong app và email (bài mới, hạn nộp, có điểm); API thống kê cho giảng viên: số học viên, tỉ lệ hoàn thành, điểm trung bình                                       | Thảo luận realtime theo lớp; xuất báo cáo PDF/Excel; nhắc học khi học viên bỏ dở lâu ngày                 |

**Yêu cầu phi chức năng** (nên có số cụ thể để bảo vệ khi vấn đáp):

- **Hiệu năng:** 200 học viên xem video cùng lúc mà không giật, nhờ HLS và cache; API trả về dưới 300 ms. Có kịch bản load test (k6) để chứng minh.
- **Bảo mật:** video không tải lậu được bằng link trực tiếp (dùng signed URL có hạn); đáp án bài kiểm tra không bao giờ gửi xuống trình duyệt; phân quyền theo vai trò (JWT + RBAC).
- **Tin cậy:** không mất tiến độ hay bài làm dở khi tải lại trang hoặc rớt mạng.
- **Dễ mở rộng:** thêm loại bài học, loại câu hỏi, cách chấm, nơi lưu file, kênh thông báo mà không sửa code cũ (Open/Closed). Đây là lý do chính để dùng pattern.
- **Kiểm thử:** tầng Domain và Application có unit test, độ phủ từ 70% trở lên.

## 3. Kiến trúc

Nhóm chọn **Modular Monolith** với **Clean Architecture** bên trong từng module, và cho các module giao tiếp qua **event bus nội bộ**. Riêng việc xử lý video (chuyển sang HLS) chạy bằng **worker nền** qua hàng đợi, để upload video dài không làm treo API.

&#91;embedded content: kiến trúc tổng thể · 5 module, 1 event bus\]

Ví dụ một luồng: học viên xem xong video, M3 phát sự kiện `LessonCompleted`. M3 tự kiểm tra điều kiện để mở khóa bài tiếp theo, M5 cập nhật dashboard giảng viên, và nếu đó là bài cuối thì M3 phát `CourseCompleted` để cấp chứng chỉ. Không module nào gọi thẳng vào module khác.

**Vì sao không chọn kiến trúc khác** (nên ghi thành ADR):

| Phương án                | Lý do không chọn                                                                                                                                   |
| --------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------- |
| Layered truyền thống      | Tầng nghiệp vụ phụ thuộc trực tiếp vào CSDL, khó test, khó thay nơi lưu file                                                              |
| Microservices               | 5 người phải lo thêm network, transaction phân tán, triển khai nhiều service; tốn công mà không tăng giá trị ở quy mô 200 học viên |
| Monolith không chia module | Code 5 người dễ dính chéo, khó chia việc và khó bảo vệ khi vấn đáp                                                                      |

Nếu giảng viên yêu cầu microservices, M2 (video) là ứng viên tách đầu tiên vì tải và công nghệ khác hẳn phần còn lại. Khi đó event bus nội bộ được thay bằng RabbitMQ; ranh giới module hiện tại đã cho phép làm việc này.

## 4. Design pattern

Nền tảng học trực tuyến đủ rộng để dùng cả 22 pattern, và cái nào cũng có chỗ đứng tự nhiên. Cột “Nếu không dùng” là câu trả lời cho câu hỏi vấn đáp hay gặp nhất: vì sao cần pattern này.

| #  | Pattern                 | Nhóm      | Module | Dùng ở đâu                                                                                                                    | Nếu không dùng                                                              |
| -- | ----------------------- | ---------- | ------ | --------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------ |
| 1  | Factory Method          | Creational | M1, M4 | `LessonFactory` tạo bài video / đọc / tài liệu / kiểm tra; `QuestionFactory` tạo 4 loại câu hỏi                    | `switch` theo loại rải khắp nơi, thêm loại mới phải sửa nhiều file |
| 2  | Abstract Factory        | Creational | M5     | Bộ xuất báo cáo: `PdfReportFactory`, `ExcelReportFactory` cùng tạo header, bảng, biểu đồ                            | Trộn thành phần PDF với Excel, báo cáo lỗi định dạng                 |
| 3  | Builder                 | Creational | M1, M4 | `CourseBuilder` dựng khóa học nhiều bước; `QuizBuilder` sinh đề theo ma trận                                         | Constructor quá nhiều tham số, dễ tạo đối tượng thiếu phần          |
| 4  | Prototype               | Creational | M1     | Nhân bản khóa học sang học kỳ mới, deep copy cả cây chương bài                                                        | Phải tạo lại từng chương, từng bài bằng tay                           |
| 5  | Singleton               | Creational | Chung  | Cấu hình hệ thống, event bus (qua DI container)                                                                               | Nhiều bản cấu hình lệch nhau                                              |
| 6  | Adapter                 | Structural | M2     | `LocalStorage`, `S3Storage`, `YouTubeEmbed` đưa về cùng interface `MediaStorage`                                      | Code dính chặt vào SDK của một nhà cung cấp                             |
| 7  | Bridge                  | Structural | M5     | Loại thông báo (bài mới, hạn nộp, có điểm) × kênh gửi (in-app, email) tách thành hai cây lớp                     | Bùng nổ lớp: 3 loại × 2 kênh = 6 lớp, thêm kênh mới thành 9         |
| 8  | Composite               | Structural | M1     | Khóa → Chương → Bài; tính tổng thời lượng, đếm bài đệ quy                                                         | Xử lý riêng từng cấp, code lặp                                           |
| 9  | Decorator               | Structural | M1     | Gắn thêm cho bài học: phụ đề, tài liệu đính kèm, hạn mở bài                                                        | Bùng nổ lớp con: `VideoWithSubtitleAndAttachment`…                       |
| 10 | Facade                  | Structural | M2     | `MediaUploadFacade`: nhận file → lưu → đẩy vào hàng đợi xử lý → tạo thumbnail                                     | Controller phải gọi nhiều service theo đúng thứ tự                      |
| 11 | Flyweight               | Structural | M4     | Nội dung câu hỏi dùng chung giữa hàng trăm lượt làm bài; mỗi lượt chỉ giữ thứ tự và đáp án đã chọn       | Mỗi lượt làm bài chép lại toàn bộ câu hỏi, tốn bộ nhớ            |
| 12 | Proxy                   | Structural | M2     | Kiểm tra đã đăng ký khóa rồi mới cấp signed URL; cache metadata video                                                   | Kiểm tra quyền trộn vào logic phát video                                  |
| 13 | Chain of Responsibility | Behavioral | M3     | Chuỗi điều kiện mở khóa bài: đã đăng ký → xong bài trước → đạt kiểm tra → đến ngày mở                    | Một hàm `if` dài, khó thêm hay tắt từng điều kiện                  |
| 14 | Command                 | Behavioral | M4     | Thao tác chấm bài: cho điểm, sửa điểm, gia hạn nộp; có log và hoàn tác                                              | Không truy vết được ai sửa điểm, không hoàn tác được             |
| 15 | Iterator                | Behavioral | M3     | Duyệt lộ trình học: bài tiếp theo, bài trước, bỏ qua bài đã xong                                                     | Lộ cấu trúc cây khóa học ra giao diện                                   |
| 16 | Mediator                | Behavioral | M5     | `DiscussionRoom` điều phối học viên, giảng viên, trợ giảng trong thảo luận                                           | Các đối tượng gọi chéo nhau, phụ thuộc chằng chịt                   |
| 17 | Memento                 | Behavioral | M3, M4 | Lưu vị trí xem video; lưu bài kiểm tra đang làm dở để khôi phục                                                      | Lộ trạng thái nội bộ ra ngoài                                            |
| 18 | Observer                | Behavioral | Chung  | Event bus: `LessonCompleted`, `QuizSubmitted`, `CourseCompleted`                                                            | Module phát sự kiện phải biết hết nơi nhận                             |
| 19 | State                   | Behavioral | M3, M4 | Đăng ký khóa: Enrolled → InProgress → Completed → Certified; lượt làm bài: InProgress → Submitted → Graded           | `if (status == …)` ở mọi hàm, dễ chuyển trạng thái sai               |
| 20 | Strategy                | Behavioral | M4     | Cách chấm: thường / trừ điểm sai / từng phần; cách tính điểm khóa: lấy cao nhất / trung bình / lần cuối        | Sửa hàm chấm mỗi lần thêm cách mới                                     |
| 21 | Template Method         | Behavioral | M2     | Quy trình xử lý media chung (kiểm tra → xử lý → lưu → báo xong), mỗi loại video / ảnh / PDF override bước xử lý | Lặp code quy trình ở mỗi loại file                                        |
| 22 | Visitor                 | Behavioral | M3, M5 | Duyệt cây khóa học để tính % hoàn thành, thống kê thời lượng, xuất mục lục                                       | Nhét logic thống kê vào các lớp domain                                   |

Các cặp hay bị hỏi so sánh, nên chuẩn bị trước: **State vs Strategy**, **Decorator vs Proxy**, **Factory Method vs Abstract Factory**, **Bridge vs Adapter**, **Facade vs Mediator**, **Command vs Memento** (cùng hỗ trợ hoàn tác nhưng khác cách).

## 5. Phân công

Mỗi người sở hữu trọn một module từ Domain tới API, kèm 4–5 pattern và một việc chung. Khối lượng khá đều: M2 nặng kỹ thuật (video), M4 nặng nghiệp vụ, M5 nhiều API thống kê.

| Thành viên         | Module                                   | Pattern phụ trách                                                               | Việc chung                                                              | Review chéo |
| -------------------- | ---------------------------------------- | --------------------------------------------------------------------------------- | ------------------------------------------------------------------------ | ------------ |
| TV1 (nhóm trưởng) | M3. Học tập và tiến độ             | State, Chain of Responsibility, Iterator, Memento, Visitor                        | Kiến trúc tổng thể, event bus, ADR, tích hợp                       | M1           |
| TV2                  | M1. Khóa học và nội dung             | Factory Method, Builder, Prototype, Composite, Decorator                          | Thiết kế CSDL                                                          | M3           |
| TV3                  | M2. Video và media                      | Adapter, Facade, Proxy, Template Method                                           | Worker nền, Docker, load test                                           | M5           |
| TV4                  | M4. Kiểm tra và đánh giá            | Strategy, Command, Flyweight (dùng lại Factory Method, Builder, State, Memento) | Xác thực và phân quyền                                              | M2           |
| TV5                  | M5. Tương tác, thông báo, báo cáo | Observer, Bridge, Mediator, Abstract Factory, Singleton                           | CI/CD, tài liệu API, khung frontend (layout, đăng nhập, API client) | M4           |

Quy tắc: mỗi người phải giải thích được module mình review chéo, vì giảng viên có thể hỏi bất kỳ ai về bất kỳ phần nào.

## 6. Công nghệ và cấu trúc thư mục

Đề xuất dùng NestJS (TypeScript) vì framework này có sẵn DI, module và event emitter, khớp với Clean Architecture. Nếu nhóm quen Java thì Spring Boot thay thế tương đương.

| Lớp       | Công nghệ                                                                                                  |
| ---------- | ------------------------------------------------------------------------------------------------------------ |
| Backend    | NestJS, TypeORM hoặc Prisma                                                                                 |
| CSDL       | PostgreSQL; Redis để cache; BullMQ làm hàng đợi cho worker xử lý video                               |
| Realtime   | Socket.IO (WebSocket) cho thảo luận và thông báo; video: FFmpeg chuyển sang HLS, phát bằng hls.js    |
| Frontend   | React + Vite, TailwindCSS, shadcn/ui; API client sinh tự động từ OpenAPI (orval)                         |
| Kiểm thử | Jest (unit), Supertest (API), Testcontainers (integration test với PostgreSQL, Redis thật), k6 (load test) |
| Hạ tầng  | Docker Compose, GitHub Actions                                                                               |
| Tài liệu | PlantUML hoặc draw.io cho UML, ADR dạng Markdown                                                           |

Cấu trúc thư mục backend, mỗi module có đủ 4 tầng:

```
src/
  modules/
    course/
      domain/          # entity, value object, interface (không phụ thuộc framework)
      application/     # use case, DTO, port
      infrastructure/  # repository, storage (Adapter), cache (Proxy)
      presentation/    # controller, WebSocket gateway
    media/
    learning/
    assessment/
    engagement/
  shared/
    events/            # định nghĩa domain event dùng chung
    kernel/            # config, base class, tiện ích
docs/
  adr/                 # mỗi quyết định kiến trúc một file
  uml/
  patterns/            # mỗi pattern một file: vấn đề, class diagram, code before/after
```

Quy tắc phụ thuộc: module chỉ gọi nhau qua event hoặc interface public trong `application`, không import trực tiếp `domain` hay `infrastructure` của module khác. Nên kiểm tra tự động bằng `dependency-cruiser` trong CI.

## 7. Kế hoạch theo tuần

Kế hoạch giả định nhóm có 10 tuần. Mốc quan trọng nhất là có bản chạy end-to-end vào cuối tuần 6.

&#91;embedded content: kế hoạch 10 tuần · 5 giai đoạn, 3 mốc kiểm tra\]

Mỗi giai đoạn cả 5 người làm song song trên module của mình. Họp ngắn mỗi tuần để review PR chéo và cập nhật ADR. Nếu tuần 6 chưa demo được, cắt các mục ở cột Mở rộng của mục 2, nhưng giữ đủ pattern.

## 8. Dùng Claude Code và chuẩn bị vấn đáp

Nguyên tắc: nhóm tự thiết kế, Claude Code viết code theo thiết kế đó. Khi vấn đáp, nhóm bảo vệ thiết kế của mình chứ không phải code do AI sinh ra.

**Quy trình cho mỗi pattern:**

1. Tự vẽ class diagram và viết vài dòng về vấn đề cần giải quyết trong `docs/patterns/`.
2. Giao Claude Code sinh code theo diagram, kèm unit test.
3. Tự đọc lại toàn bộ code. Chỗ nào không giải thích được thì hỏi Claude hoặc viết lại.
4. Viết đoạn code “before” (khi chưa dùng pattern) để so sánh lúc trình bày.
5. Review chéo qua pull request trước khi merge.

**Thiết lập Claude Code cho cả nhóm:**

- Đặt file `CLAUDE.md` ở gốc repo, ghi quy tắc kiến trúc (4 tầng, cấm import chéo module, cách đặt tên, bắt buộc có test). Nhờ vậy code của 5 người nhất quán.
- Mỗi người làm trên nhánh riêng theo module, tránh xung đột.
- Lưu lại các prompt quan trọng để có thể trình bày cách nhóm dùng AI nếu được hỏi.

**Câu hỏi vấn đáp thường gặp, cần chuẩn bị trước:**

- Vì sao chọn Modular Monolith mà không chọn microservices? Khi nào thì nên tách?
- Clean Architecture khác Layered Architecture truyền thống ở điểm nào? Dependency Inversion thể hiện ở đâu trong code?
- Chỉ vào code: pattern X nằm ở đâu, nếu bỏ đi thì hỏng gì?
- Thêm một loại bài học (hoặc cách chấm, kênh thông báo) mới thì phải sửa những file nào?
- 200 người cùng xem video, và một giảng viên upload video 1 GB, thì hệ thống xử lý ra sao?
- Học viên đang làm bài thì rớt mạng thì luồng khôi phục chạy thế nào?
- Phần nào do Claude Code viết, phần nào nhóm tự quyết định?

**Demo nên chuẩn bị sẵn:** kịch bản end-to-end khoảng 5 phút trên giao diện web, kèm Postman collection để chỉ vào từng API, (giảng viên tạo khóa, upload video → học viên học, bài sau tự mở khóa → làm bài kiểm tra, rớt mạng rồi khôi phục → giảng viên chấm bài tập → nhận chứng chỉ), cùng một lần thêm loại bài học mới ngay trước mặt giảng viên để chứng minh nguyên tắc Open/Closed.

**Vì trọng tâm là backend, giảng viên dễ hỏi sâu thêm về:**

- Transaction khi nộp bài kiểm tra: chấm điểm và cập nhật tiến độ có cùng một transaction không? Nếu không thì đảm bảo nhất quán thế nào?
- Hai request cùng cập nhật tiến độ một học viên thì xử lý ra sao (optimistic locking)?
- Worker xử lý video bị chạy lại thì có tạo trùng file không (idempotency, retry)?
- Cache metadata khóa học ở đâu, khi giảng viên sửa bài thì xóa cache thế nào?
- Event bus nội bộ: nếu module nhận sự kiện bị lỗi thì sự kiện có mất không (outbox pattern)?
