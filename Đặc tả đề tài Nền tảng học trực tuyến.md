# Đặc tả đề tài: Nền tảng học trực tuyến

Nov 30, 2026 · @chinhde · Cập nhật 01/12/2026 (bản nháp chờ review)

## 1. Tổng quan

Nhóm 5 người xây dựng nền tảng học trực tuyến kiểu Coursera hoặc Udemy thu nhỏ: giảng viên tạo khóa học gồm video, bài đọc, tài liệu và bài kiểm tra; học viên đăng ký, học theo lộ trình, làm bài, nhận chứng chỉ. Kiến trúc là Modular Monolith kết hợp Clean Architecture, áp dụng design pattern GoF ở nơi phù hợp.

**Mục tiêu môn học:** chứng minh được việc chọn kiến trúc có lý do, và mỗi pattern giải quyết một vấn đề cụ thể của nghiệp vụ.

**Trọng tâm: nghiệp vụ, kiến trúc, design pattern và backend.** Đây là phần nhóm tự thiết kế và bảo vệ khi vấn đáp. Ngoài code nghiệp vụ, công sức dồn vào test, tài liệu API và các vấn đề backend như transaction, xử lý đồng thời, cache, xử lý nền.

**Nguyên tắc chọn tính năng:** giữ tính năng chứng minh được một quyết định kiến trúc; tính năng còn lại thì bỏ hoặc làm bản tối giản.

**Phạm vi:**

- Có: quản lý khóa học nhiều cấp, nhiều loại bài học; video từ YouTube và video tự upload; theo dõi tiến độ, mở khóa bài theo điều kiện; bài kiểm tra và bài tập; hỏi đáp theo bài học; thông báo; báo cáo cho giảng viên.
- Không làm: thanh toán, bán khóa học (đăng ký miễn phí hoặc bằng mã lớp), livestream, ứng dụng mobile, gợi ý khóa học bằng AI, nhúng Vimeo, phụ đề, thumbnail tự động, lộ trình gồm nhiều khóa, ghi chú theo mốc thời gian video, import câu hỏi từ Excel, phúc khảo, chống gian lận chuyển tab, tag và tìm kiếm nâng cao, nhắc học khi bỏ dở lâu ngày.

**Actor:**

| Actor        | Việc chính                                                                                              |
| ------------ | --------------------------------------------------------------------------------------------------------- |
| Admin        | Tạo tài khoản, khóa/mở người dùng, gán vai trò, quản lý danh mục đơn giản |
| Giảng viên | Tạo khóa học, upload video, soạn bài kiểm tra, chấm bài tập, trả lời hỏi đáp, xem báo cáo |
| Trợ giảng  | Chấm bài tập, trả lời hỏi đáp trong khóa được phân công                                     |
| Học viên   | Tự đăng ký tài khoản, đăng ký khóa, xem bài, làm bài kiểm tra, nộp bài tập, hỏi đáp, nhận chứng chỉ |

## 2. Yêu cầu

Hệ thống gồm 5 module nghiệp vụ và 1 module phụ **Identity**. Mỗi module chia hai mức: **MVP** bắt buộc phải xong để demo, và **Mở rộng** chỉ làm nếu còn thời gian.

**Yêu cầu chức năng:**

| Module                                   | MVP (bắt buộc)                                                                                                                                                                                                                                                                                                                                                | Mở rộng (nếu còn thời gian)             |
| ---------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------- |
| M0. Identity (phụ)                      | Đăng ký, đăng nhập, JWT; RBAC với ba vai trò hệ thống; khóa/mở người dùng, gán vai trò (tài khoản mẫu có thể tạo bằng seed)                                                                                                                                                                                                                                      | —                                           |
| M1. Khóa học và nội dung             | Cây Khóa → Chương → Bài; 4 loại bài: video, bài đọc (Markdown), tài liệu tải về, bài kiểm tra; tài liệu đính kèm và hạn mở bài; API nhận thứ tự bài mới (chưa cần kéo thả); xuất bản/ẩn khóa; thành viên khóa (giảng viên, trợ giảng); nhân bản khóa (một API, dùng lại file media); danh mục đơn giản | Duyệt khóa học bởi admin                 |
| M2. Video và media                      | Bài video từ YouTube; upload video, ảnh, PDF; chuyển video sang HLS và phát hỗ trợ tua; link xem có hạn cho video upload, chỉ người đã đăng ký mới được cấp. Làm theo bậc (xem bảng dưới)                                                                                                                                           | —                                           |
| M3. Học tập và tiến độ             | Đăng ký khóa (miễn phí hoặc bằng mã lớp); đánh dấu hoàn thành bài; lưu vị trí xem để xem tiếp; % hoàn thành khóa; mở khóa bài theo điều kiện (xem đủ 80% video, đạt bài kiểm tra trước); chứng chỉ PDF một mẫu cố định                                                                                            | —                                           |
| M4. Kiểm tra và đánh giá            | Ngân hàng câu hỏi 4 loại (form đơn giản); sinh đề theo ma trận (số câu theo chủ đề và độ khó), đảo câu; làm bài có giờ, tự lưu, tự nộp khi hết giờ; chấm tự động theo nhiều cách; bài tập tự luận nộp file, chấm và nhận xét; hoàn tác lần sửa điểm gần nhất                                            | —                                           |
| M5. Tương tác, thông báo, báo cáo | Hỏi đáp theo bài học qua REST; thông báo trong app (client lấy định kỳ) và email (thử bằng Mailpit); API thống kê: số học viên, tỉ lệ hoàn thành, điểm trung bình; xuất một báo cáo PDF và Excel gồm tiêu đề, bảng, một biểu đồ đơn giản                                                                             | Hiện bình luận mới theo thời gian thực |

**Tính năng bổ sung (đã làm):**

| Nhóm | Nội dung |
| ---- | -------- |
| Công khai | Landing page; danh mục, danh sách khóa đã xuất bản có tìm theo tên; trang giới thiệu khóa có mô tả, ảnh bìa và mục lục (không lộ nội dung bài), không cần đăng nhập |
| Tài khoản, học tập | Hồ sơ cá nhân, đổi mật khẩu; lịch sử làm bài (điểm từng lần, không lộ đáp án); hủy đăng ký (giữ tiến độ) |
| Người dạy, quản trị | Tổng quan giảng viên (số khóa, số học viên, khóa đông nhất, học viên mới theo tháng); tìm học viên trong lớp; tổng quan quản trị; nhật ký thao tác quản trị ghi qua integration event |
| AI (tùy chọn) | Soạn câu hỏi nháp (giảng viên duyệt rồi mới vào ngân hàng), tóm tắt bài, nhận xét bài làm, nhận xét số liệu báo cáo. Tắt khi không có API key; không gửi tên, email hay đáp án; hạn mức theo giờ cho mỗi người dùng |
| Lọc và hộp việc | Môn học cho khóa, lọc danh mục theo lớp và môn; trang Chấm bài và Hỏi đáp gộp mọi khóa của giảng viên, trợ giảng |
| Quản trị bổ sung | Lọc tài khoản, đặt lại mật khẩu, trang phân quyền vai trò hệ thống (ADR-0012) |
| Thống kê trên web | Biểu đồ ở trang tổng quan quản trị, tổng quan giảng viên, báo cáo khóa, khóa của tôi, lịch sử làm bài |
| Độ an toàn, nhắc việc | Đổi hoặc đặt lại mật khẩu làm token cũ hết hiệu lực; nhắc học viên chưa nộp khi bài tập còn dưới 24 giờ |
| Không làm | Quên mật khẩu, giá và doanh thu, cấu hình hệ thống, admin sửa nội dung khóa, chế độ tối, kéo thả |

**Các bậc làm video:**

| Bậc | Nội dung                                                                               | Thời điểm                            |
| ---- | --------------------------------------------------------------------------------------- | --------------------------------------- |
| 1    | Bài video YouTube; lưu vị trí và tính đủ 80% bằng YouTube IFrame Player API    | Tuần 3–4                              |
| 2    | Upload MP4 → worker → HLS 1 độ phân giải (720p, không phóng to video nhỏ hơn) | Thử từ tuần 3, xong trong tuần 4–6 |
| 3    | Link xem có hạn                                                                       | Trước mốc tuần 6                    |
| 4    | Thêm 360p; upload multipart cho file lớn                                              | Tuần 7–8                              |

- Video YouTube **không** được bảo vệ bằng link có hạn: người có link YouTube vẫn chia sẻ được. Yêu cầu bảo vệ video chỉ áp dụng cho video upload.
- Ở bậc 2, link chưa được bảo vệ nên chỉ dùng trong môi trường phát triển.
- Nếu trễ tiến độ, cắt bậc 4 trước. Việc này làm giảm yêu cầu nhiều độ phân giải và file lớn, nên cần giảng viên đồng ý.

**Frontend:** chỉ làm các màn hình trong kịch bản demo; chức năng còn lại trình diễn qua Postman.

**Yêu cầu phi chức năng:**

- **Hiệu năng:** 200 học viên xem video upload cùng lúc mà không giật; API (không tính upload) có p95 dưới 300 ms, kể cả khi worker đang chuyển mã. Kịch bản k6 đo riêng API và luồng phát video, có tính băng thông (ví dụ 200 × 3 Mbps ≈ 600 Mbps), ghi rõ cấu hình máy đo.
- **Bảo mật:** link video upload không có token, token sai hoặc hết hạn thì bị từ chối. Cơ chế này không chặn việc chia sẻ link còn hạn hay người có quyền xem tự tải video. Đáp án bài kiểm tra không bao giờ gửi xuống trình duyệt. Phân quyền hai lớp (mục 3.6).
- **Tin cậy:** không mất tiến độ hay bài làm dở đã được server lưu khi tải lại trang hoặc rớt mạng; event quan trọng không mất khi tiến trình dừng.
- **Dễ mở rộng:** thêm loại bài học, loại câu hỏi, cách chấm, nơi lưu file, kênh thông báo bằng cách thêm code và đăng ký, không sửa logic cũ (Open/Closed).
- **Tính module:** CI fail khi module truy cập phần nội bộ của module khác, có phụ thuộc vòng hoặc sai hướng phụ thuộc giữa các tầng.
- **Kiểm thử:** tầng Domain và Application có unit test, độ phủ từ 70% trở lên.

## 3. Kiến trúc

**Modular Monolith**, bên trong mỗi module theo **Clean Architecture**. Module giao tiếp qua contract (đồng bộ) và integration event có outbox (bất đồng bộ). Xử lý video chạy bằng **worker nền** để không làm treo API.

### 3.1. Triển khai

```
Trình duyệt (React)
   │ REST                  │ upload, xem video (link ký sẵn)
   ▼                       ▼
 API (Spring Boot) ──────► Object storage (tương thích S3)
   │        │                                 ▲
   ▼        ▼                                 │
PostgreSQL  Redis (cache)      Worker (FFmpeg) ┘
   ▲                              │
   └── hàng đợi video, event ───────┘
```

- Một codebase, một file JAR, chạy hai container với profile `api` và `worker`. Chỉ worker xử lý job.
- Byte video không đi qua API: client upload thẳng vào storage bằng URL có hạn, video upload được phát bằng playlist ký sẵn (ADR-0008).
- Worker bị giới hạn CPU, mỗi lúc chuyển mã một video. Video có trạng thái `Processing` → `Ready` hoặc `Failed` (cho thử lại).
- Giới hạn dung lượng, thời lượng upload; timeout của job đủ dài cho file lớn nhất.
- Bảo vệ HLS (ADR-0008): sau khi kiểm tra quyền, API cấp token HMAC (hạn 4 giờ) nằm trong đường dẫn playlist `/playback/{token}/index.m3u8`; API đọc playlist và thay mỗi segment bằng link đọc có chữ ký của S3, cùng hạn. Bucket luôn riêng tư. Không dùng Nginx `secure_link` vì Nginx phải tự xác thực với storage hoặc phải mở quyền đọc ẩn danh.

### 3.2. Ranh giới module

| Nhu cầu                     | Cách giao tiếp                                              |
| ---------------------------- | ------------------------------------------------------------- |
| Cần câu trả lời ngay     | Gọi đồng bộ qua `contracts` của module kia, chỉ đọc |
| Báo một việc đã xảy ra | Integration event, có ghi lại để gửi lại                |

Phụ thuộc khi biên dịch (tính cả gọi đồng bộ, nghe event và cài interface) không được tạo vòng. `A → B` nghĩa là A dùng `contracts` của B:

```
M3 Learning   ─► M1 Course, M2 Media, M4 Assessment, Identity
M1 Course     ─► M2 Media, Identity
M4 Assessment ─► M1 Course, Identity
M2 Media      ─► Identity
M5 Engagement ─► mọi module; không module nào phụ thuộc M5
```

- M3 nghe `QuizGraded` của M4 và tự lưu kết quả đạt/chưa đạt để mở khóa bài.
- M1 nghe `MediaReady` của M2. M2 lưu `courseId` lúc upload.
- **Đảo phụ thuộc:** khi module cần hỏi mà gọi thẳng sẽ tạo vòng, nó khai báo interface trong `contracts` của mình, module biết câu trả lời cài đặt. M2 khai báo `MediaUploadPolicy` (M1 cài) và `PlaybackAccessPolicy` (M3 cài); M4 khai báo `QuizAccessPolicy` (M3 cài).
- Contract và event đặt trong `contracts` của module sở hữu; `shared` không chứa event nghiệp vụ.
- M3 không cần biết video đến từ đâu, chỉ nhận các đoạn đã xem. Port `VideoSource` trả thông tin phát; frontend có một player cho mỗi loại.
- M5 tự dựng bảng đọc (projection) từ event để làm thống kê, không join chéo module.

Ví dụ: học viên xem đủ video, M3 cập nhật tiến độ và phát `LessonCompleted`; M5 cập nhật số liệu cho giảng viên. Việc mở khóa bài tiếp theo nằm trong M3. Nếu là bài cuối, M3 phát `CourseCompleted` và cấp chứng chỉ.

### 3.3. Dữ liệu

- Mỗi module một schema PostgreSQL, chỉ đọc ghi schema của mình.
- Không có foreign key hay join chéo schema, chỉ tham chiếu bằng ID. Nhóm tự bảo đảm toàn vẹn, ví dụ xóa mềm bài học đã có tiến độ.
- Giảng viên sửa khóa đang có người học: giữ ID bài ổn định, phát `CourseOutlineChanged` để xóa cache outline và tính lại tiến độ. Người đã hoàn thành không bị tụt xuống dưới 100%.
- Cache trong MVP: outline khóa học và metadata video, xóa khi nội dung thay đổi. Quyền truy cập được kiểm tra trước khi trả dữ liệu từ cache.

### 3.4. Nhất quán và độ tin cậy

```
[1 transaction ở M4]  lưu bài nộp + điểm + bản ghi event QuizGraded cho từng listener
        ▼
Event Publication Registry (Spring Modulith)
        ├─► M3: cập nhật tiến độ, mở khóa bài
        └─► M5: cập nhật thống kê, gửi thông báo
```

- M4 và M3 không dùng chung transaction; hai bên nhất quán cuối cùng, giao diện phải chịu được độ trễ ngắn.
- Registry đóng vai trò outbox. Nhóm phải cấu hình hoặc viết cơ chế gửi lại event chưa hoàn tất.
- Event được xử lý trong tiến trình phát nó, nên worker phải nạp các listener của event nó phát (ví dụ `MediaReady`).
- Event có thể đến nhiều lần: consumer lưu `(event_id, consumer)` cùng transaction với phần xử lý. Với email, không bảo đảm tuyệt đối chỉ gửi một lần.
- Cập nhật tiến độ đồng thời: optimistic locking (`@Version`), thử lại khi xung đột; giữ version khi map giữa domain và JPA.
- Điều kiện 80%: tính trên hợp các đoạn đã xem, không dùng vị trí cuối. Dữ liệu do trình duyệt gửi nên không chống được gian lận tuyệt đối.
- Làm bài có giờ: server giữ deadline, autosave có số revision, job tự nộp khi hết giờ.
- Worker chạy lại: ghi vào đường dẫn cố định theo `assetId` và phiên bản, xong hết mới đánh dấu `Ready`.

### 3.5. Cấu trúc bên trong module

```
presentation ──► application ──► domain
infrastructure ──► application, domain
```

| Từ                | Được dùng                                               |
| ------------------ | ----------------------------------------------------------- |
| `domain`         | `domain` cùng module, `shared/kernel`                  |
| `application`    | `domain`, `application` cùng module, `shared/kernel`, `contracts` |
| `presentation`   | `application` cùng module, `contracts`                 |
| `infrastructure` | `application`, `domain`, `shared`, `contracts`      |
| `contracts`      | Chỉ kiểu dữ liệu và interface thuần                   |
| Module khác       | Chỉ `contracts`                                          |

- Class cấu hình của module được dùng mọi tầng để nối port với adapter.
- `domain` và `application` không dùng Spring hay JPA. JPA entity đặt ở `infrastructure`, có mapper.
- Use case quản lý transaction qua port `UnitOfWork` (adapter bọc `TransactionTemplate`); dữ liệu và event được ghi trong cùng transaction.
- Chỉ tạo port ở nơi chạm ra ngoài (CSDL, storage, job, module khác) hoặc nơi thật sự có nhiều cách làm.

### 3.6. Phân quyền

Hai lớp RBAC (ADR-0009): **vai trò hệ thống** (Admin, giảng viên, học viên) và **tư cách trong từng khóa** (giảng viên, trợ giảng). Mỗi vai trò là một tập quyền. Quản trị viên chỉnh được quyền của vai trò hệ thống (ADR-0012), trừ quyền quản lý người dùng; quyền theo khóa cố định. Kiểm tra quyền ở use case, không chỉ ở filter. Ví dụ trợ giảng chỉ chấm được khóa được phân công, và không xem được ngân hàng câu hỏi hay báo cáo.

### 3.7. Vì sao không chọn kiến trúc khác

| Phương án                | Lý do không chọn                                                                                                                                                                                                             |
| --------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Layered truyền thống      | Tầng nghiệp vụ phụ thuộc trực tiếp vào CSDL, khó test, khó thay nơi lưu file                                                                                                                                        |
| Microservices               | Thêm network, nhất quán phân tán, triển khai và giám sát nhiều service; chưa có nhu cầu scale hay triển khai độc lập, nhu cầu xử lý video đã được worker giải quyết; dễ thành distributed monolith |
| Monolith không chia module | Code 5 người dễ dính chéo, khó chia việc và khó bảo vệ khi vấn đáp                                                                                                                                                |

**Khi nào tách M2:** khi xử lý media cần team hoặc lịch triển khai riêng, hoặc cần cô lập lỗi và scale API media độc lập (nếu chỉ thiếu sức chuyển mã thì tăng số worker). Khi tách: thay adapter trong tiến trình bằng HTTP/gRPC, đưa event qua message broker, chuyển schema sang database riêng, bổ sung timeout, xác thực giữa service và giám sát.

### 3.8. Chứng minh thuộc tính kiến trúc

| Thuộc tính  | Chiến thuật                          | Bằng chứng                                                                                         |
| ------------- | -------------------------------------- | ---------------------------------------------------------------------------------------------------- |
| Hiệu năng   | HLS, link ký sẵn, cache, worker riêng | k6 theo mục 2                                                                                       |
| Dễ mở rộng | Port, Strategy, Factory                | Thêm loại bài mới, cho xem diff cả backend và frontend                                         |
| Tính module  | `contracts`, schema riêng           | Test Spring Modulith và ArchUnit trong CI (không bắt được join SQL chéo schema, phải review) |
| Tin cậy      | Event registry, idempotency            | Tắt worker giữa chừng, bật lại, dữ liệu vẫn đúng                                           |
| Bảo mật     | Link có hạn, phân quyền theo khóa | Test link hết hạn và trợ giảng truy cập khóa khác                                            |

### 3.9. Tài liệu kiến trúc

- **Sơ đồ** (`docs/architecture/`, nguồn PlantUML, ảnh SVG trong `out/`): C4 Context, Container, Component; deployment; 3 sequence diagram (upload video, nộp bài, xem video).
- **ADR:** Modular Monolith; Clean Architecture; Spring Boot; giao tiếp giữa module; schema riêng; event và outbox; worker riêng; nguồn video và bảo vệ HLS; phân quyền hai lớp (0009); nhật ký quản trị qua event (0010); tính năng AI sau một port (0011); quản trị viên chỉnh quyền vai trò (0012).

## 4. Design pattern

**Nguyên tắc pattern:** chỉ áp dụng pattern GoF khi nghiệp vụ thật sự cần và phù hợp. Mỗi pattern phải chỉ ra được vấn đề đang có và vì sao cách đơn giản hơn không đủ. Không thêm tính năng chỉ để có chỗ đặt pattern; số lượng pattern là kết quả, không phải mục tiêu.

### Mức áp dụng

| Mức | Pattern | Điều kiện |
| --- | --- | --- |
| Nên dùng | Observer, Strategy, Adapter, State, Factory Method, Composite, Template Method, Chain of Responsibility | Vấn đề đã có trong MVP. Vẫn phải kiểm tra lại khi thiết kế module |
| Chỉ khi đạt điều kiện | Builder | Dựng nhiều bước và phải kiểm tra tính đầy đủ (ví dụ sinh đề theo ma trận) |
| | Facade | Một thao tác phải phối hợp từ ba thành phần trở lên theo thứ tự |
| | Command | Cần hoàn tác hoặc lưu lại thao tác để truy vết |
| | Proxy | Cần chen kiểm soát truy cập hoặc cache mà giữ nguyên interface |
| | Memento | Phải khôi phục trạng thái mà không lộ nội bộ; nếu một DTO là đủ thì không dùng |
| | Bridge | Hai trục đều có từ hai biến thể có hành vi khác nhau |
| | Abstract Factory | Từ hai họ, mỗi họ từ hai sản phẩm phải đi cùng nhau |
| | Decorator | Hành vi tùy chọn được ghép tự do; nếu chỉ thêm trường dữ liệu thì không dùng |
| | Prototype | Có tính năng nhân bản và đối tượng tự sao chép đơn giản hơn dựng lại |
| | Visitor | Cấu trúc node ổn định và có nhiều phép tính phải thêm |
| | Iterator | Quy tắc duyệt đủ phức tạp để tách khỏi cấu trúc |
| | Mediator | Nhiều đối tượng thật sự tương tác chéo |
| | Flyweight | Đo được áp lực bộ nhớ do dữ liệu lặp lại |
| Không tự viết | Singleton | Dùng bean do Spring quản lý, không viết `getInstance()` |

Pattern không đạt điều kiện thì không áp dụng; ghi lý do vào `docs/patterns/` để trả lời khi vấn đáp. Bảng bên dưới là danh sách **ứng viên**; các pattern thật sự dùng ở `docs/patterns/README.md`.

Pattern là quyết định thiết kế bên trong module, trình bày tách khỏi quyết định kiến trúc. Cột “Nếu không dùng” trả lời câu hỏi vấn đáp: vì sao cần pattern này.

| #  | Pattern                 | Nhóm      | Module | Dùng ở đâu                                                                                                                                               | Nếu không dùng                                                              |
| -- | ----------------------- | ---------- | ------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------ |
| 1  | Factory Method          | Creational | M1, M4 | `LessonFactory` tạo bài video / đọc / tài liệu / kiểm tra; `QuestionFactory` tạo 4 loại câu hỏi                                               | `switch` theo loại rải khắp nơi, thêm loại mới phải sửa nhiều file |
| 2  | Abstract Factory        | Creational | M5     | Bộ xuất báo cáo: `PdfReportFactory`, `ExcelReportFactory` cùng tạo header, bảng, biểu đồ                                                       | Trộn thành phần PDF với Excel, báo cáo lỗi định dạng                 |
| 3  | Builder                 | Creational | M1, M4 | `CourseBuilder` dựng khóa học nhiều bước; `QuizBuilder` sinh đề theo ma trận                                                                    | Constructor quá nhiều tham số, dễ tạo đối tượng thiếu phần          |
| 4  | Prototype               | Creational | M1     | Nhân bản khóa học, deep copy cả cây chương bài                                                                                                      | Phải tạo lại từng chương, từng bài bằng tay                           |
| 5  | Singleton               | Creational | Chung  | Cấu hình hệ thống (bean singleton của Spring, xem ghi chú dưới bảng)                                                                                | Nhiều bản cấu hình lệch nhau                                              |
| 6  | Adapter                 | Structural | M2     | `LocalStorage`, `S3Storage` đưa SDK khác nhau về cùng interface `MediaStorage`                                                                    | Code dính chặt vào SDK của một nhà cung cấp                             |
| 7  | Bridge                  | Structural | M5     | Loại thông báo (bài mới, hạn nộp, có điểm) × kênh gửi (in-app, email) tách thành hai cây lớp                                                | Bùng nổ lớp: 3 loại × 2 kênh = 6 lớp, thêm kênh mới thành 9         |
| 8  | Composite               | Structural | M1     | Khóa → Chương → Bài; tính tổng thời lượng, đếm bài đệ quy                                                                                    | Xử lý riêng từng cấp, code lặp                                           |
| 9  | Decorator               | Structural | M1     | Gắn thêm cho bài học: tài liệu đính kèm, hạn mở bài                                                                                              | Bùng nổ lớp con: `VideoWithAttachmentAndOpenDate`…                       |
| 10 | Facade                  | Structural | M2     | `MediaUploadFacade`: tạo phiên upload → xác nhận file → đưa job xử lý vào hàng đợi                                                           | Controller phải gọi nhiều service theo đúng thứ tự                      |
| 11 | Flyweight               | Structural | M4     | Nội dung câu hỏi dùng chung giữa hàng trăm lượt làm bài; mỗi lượt chỉ giữ thứ tự và đáp án đã chọn                                  | Mỗi lượt làm bài chép lại toàn bộ câu hỏi, tốn bộ nhớ            |
| 12 | Proxy                   | Structural | M2     | Kiểm tra đã đăng ký khóa rồi mới cấp signed URL; cache metadata video                                                                              | Kiểm tra quyền trộn vào logic phát video                                  |
| 13 | Chain of Responsibility | Behavioral | M3     | Chuỗi điều kiện mở khóa bài: đã đăng ký → xong bài trước → đạt kiểm tra → đến ngày mở                                               | Một hàm `if` dài, khó thêm hay tắt từng điều kiện                  |
| 14 | Command                 | Behavioral | M4     | Thao tác chấm bài: cho điểm, sửa điểm, gia hạn nộp; có log; hoàn tác lần sửa điểm gần nhất                                                | Không truy vết được ai sửa điểm, không hoàn tác được             |
| 15 | Iterator                | Behavioral | M3     | Duyệt lộ trình học trong khóa: bài tiếp theo, bài trước, bỏ qua bài đã xong                                                                    | Lộ cấu trúc cây khóa học ra giao diện                                   |
| 16 | Mediator                | Behavioral | M5     | `DiscussionRoom` điều phối học viên, giảng viên, trợ giảng trong hỏi đáp (không phụ thuộc realtime)                                         | Các đối tượng gọi chéo nhau, phụ thuộc chằng chịt                   |
| 17 | Memento                 | Behavioral | M3, M4 | Lưu vị trí xem video; lưu bài kiểm tra đang làm dở để khôi phục                                                                                 | Lộ trạng thái nội bộ ra ngoài                                            |
| 18 | Observer                | Behavioral | Chung  | Domain event và integration event: `LessonCompleted`, `QuizGraded`, `CourseCompleted`                                                                 | Module phát sự kiện phải biết hết nơi nhận                             |
| 19 | State                   | Behavioral | M3, M4 | Đăng ký khóa: Enrolled → InProgress → Completed → Certified; lượt làm bài: InProgress → Submitted → Graded                                      | `if (status == …)` ở mọi hàm, dễ chuyển trạng thái sai               |
| 20 | Strategy                | Behavioral | M4     | Cách chấm: thường / trừ điểm sai / từng phần; cách tính điểm khóa: lấy cao nhất / trung bình / lần cuối                                   | Sửa hàm chấm mỗi lần thêm cách mới                                     |
| 21 | Template Method         | Behavioral | M2     | Quy trình xử lý media chung (kiểm tra → xử lý → lưu → báo xong), mỗi loại video / ảnh / PDF override bước xử lý                            | Lặp code quy trình ở mỗi loại file                                        |
| 22 | Visitor                 | Behavioral | M3, M5 | Duyệt cây khóa học để tính % hoàn thành, thống kê thời lượng, xuất mục lục. M3, M5 duyệt trên dữ liệu của mình hoặc DTO từ contract | Nhét logic thống kê vào các lớp domain                                   |

**Ghi chú:** bean singleton của Spring là một instance trong mỗi container, không giống hẳn Singleton cổ điển của GoF; `api` và `worker` mỗi bên có instance riêng. Cần hỏi giảng viên có chấp nhận không.

Các cặp hay bị hỏi so sánh: **State vs Strategy**, **Decorator vs Proxy**, **Factory Method vs Abstract Factory**, **Bridge vs Adapter**, **Facade vs Mediator**, **Command vs Memento**.

## 5. Phân công

Mỗi người sở hữu trọn một module nghiệp vụ từ Domain tới API (gồm schema của module), kèm các pattern ứng viên (mục 4) và việc chung. Số pattern mỗi người có thể giảm sau khi thiết kế.

| Thành viên         | Module                                   | Pattern ứng viên                                                                | Việc chung                                                              | Review chéo |
| -------------------- | ---------------------------------------- | --------------------------------------------------------------------------------- | ------------------------------------------------------------------------ | ------------ |
| TV1 (nhóm trưởng) | M3. Học tập và tiến độ             | State, Chain of Responsibility, Iterator, Memento, Visitor                        | Kiến trúc tổng thể, khung module, cơ chế event, ADR, tích hợp    | M1           |
| TV2                  | M1. Khóa học và nội dung             | Factory Method, Builder, Prototype, Composite, Decorator                          | Quy ước CSDL, Flyway, `UnitOfWork`                                   | M3           |
| TV3                  | M2. Video và media                      | Adapter, Facade, Proxy, Template Method                                           | Worker nền, Docker Compose, load test                            | M5           |
| TV4                  | M4. Kiểm tra và đánh giá            | Strategy, Command, Flyweight (dùng lại Factory Method, Builder, State, Memento) | Module Identity: xác thực và phân quyền                             | M2           |
| TV5                  | M5. Tương tác, thông báo, báo cáo | Observer, Bridge, Mediator, Abstract Factory, Singleton                           | CI/CD, tài liệu API, khung frontend (layout, đăng nhập, API client) | M4           |

Mỗi người phải giải thích được module mình review chéo.

## 6. Công nghệ, cấu trúc thư mục và quy tắc

### 6.1. Công nghệ

| Lớp                  | Công nghệ                                                                            |
| --------------------- | -------------------------------------------------------------------------------------- |
| Backend               | Java LTS (21 trở lên), Spring Boot, Maven, Spring Data JPA, Flyway                   |
| Module và event      | Spring Modulith (kiểm tra ranh giới, Event Publication Registry), ArchUnit           |
| Job nền, hẹn giờ   | Hàng đợi trên PostgreSQL và lịch của Spring (ADR-0007)                           |
| Bảo mật, API        | Spring Security + JWT, Argon2 hoặc BCrypt, Jakarta Bean Validation |
| Dữ liệu             | PostgreSQL; Redis và Spring Cache; object storage tương thích S3                   |
| Video                 | FFmpeg (chỉ cài trong image worker), hls.js, YouTube IFrame Player API               |
| Phát video            | Playlist ký sẵn và link đọc có chữ ký của S3 (ADR-0008), không dùng Nginx      |
| Email, vận hành     | Spring Mail, Mailpit, Actuator, Logback                                                |
| Frontend              | React + Vite, TailwindCSS, shadcn/ui, TanStack Query; API client viết tay           |
| AI (tùy chọn)       | Claude hoặc Gemini sau một port, chọn bằng biến môi trường (ADR-0011)           |
| Kiểm thử            | JUnit 5, Mockito, MockMvc, Testcontainers, JaCoCo, k6                                  |
| Hạ tầng, tài liệu | Docker Compose, GitHub Actions; PlantUML hoặc draw.io; ADR Markdown                   |

- Chọn phiên bản Spring Boot còn được hỗ trợ và bản Spring Modulith tương thích; ghim tag Docker image.
- Object storage: MinIO, image `elestio/minio` ghim theo digest trong `infra/docker-compose.yml`. Code đi qua port `MediaStorage` nên đổi được storage khác.
- Thư viện tạo PDF, Excel chọn khi làm chứng chỉ và báo cáo. Spring WebSocket chỉ thêm khi làm realtime.
- Không dùng: Kubernetes, Kafka/RabbitMQ, Elasticsearch, MongoDB, API Gateway.
- Dịch vụ video làm sẵn (Mux, Cloudflare Stream…) chỉ nêu là hướng mở rộng.

### 6.2. Cấu trúc thư mục

Một project Maven; API và worker dùng chung.

```
backend/src/main/java/com/lms/
  LmsApplication.java
  identity/  course/  media/  assessment/  engagement/
  learning/
    contracts/        # đánh dấu @NamedInterface
    domain/
    application/      # usecase/, port/
    infrastructure/   # JPA, adapter
    presentation/     # controller
    LearningConfig.java
  shared/             # kernel, config, hạ tầng chung
web/                  # React
infra/                # docker-compose, dữ liệu demo, kịch bản đo tải
docs/
  adr/  architecture/  patterns/
```

`public` trong Java không đủ giữ ranh giới, nên CI phải chạy test Spring Modulith và ArchUnit.

### 6.3. Quy tắc code

- SOLID; chỉ rõ được Dependency Inversion và Open/Closed trong code.
- Controller chỉ kiểm tra định dạng đầu vào, gọi use case, trả kết quả.
- Mỗi use case một việc nghiệp vụ (`SubmitQuizUseCase`); quy tắc nghiệp vụ nằm trong domain.
- API chỉ trả DTO. Lỗi nghiệp vụ không dùng exception HTTP; `presentation` đổi sang mã HTTP.
- Đặt tên theo chuẩn Java: class `PascalCase`, phương thức và biến `camelCase`, package chữ thường; event ở thì quá khứ; port đặt theo vai trò, adapter thêm tên công nghệ (`JpaEnrollmentRepository`).
- Git: nhánh ngắn theo việc, commit `feat:` / `fix:` / `test:`, merge qua pull request.
- **Điều kiện merge:** CI xanh; logic mới có test; đổi contract thì bên dùng phải review; đổi quyết định kiến trúc thì cập nhật ADR.

## 7. Kế hoạch theo tuần

Giả định nhóm có 10 tuần. Mốc quan trọng nhất là có bản chạy end-to-end cuối tuần 6.

| Tuần | Công việc                                                                                                                                                                                                                                 | Kết quả                           |
| ----- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------- |
| 1     | C4 Context và Container; chốt contract, event (tên, dữ liệu, bên phát, bên nghe); ERD từng schema; ADR chính                                                                                                                      | Thiết kế được cả nhóm duyệt |
| 2     | Nền tảng: khung module, event và gửi lại, CSDL, Docker Compose, đăng nhập, CI, khung frontend                                                                                                                                       | CI chạy được test kiến trúc   |
| 3     | Walking skeleton: tạo khóa 1 bài → đăng ký → hoàn thành → `LessonCompleted` → M5 cập nhật số liệu. Thử upload → FFmpeg → HLS → Nginx có token. `CompleteLesson` là use case mẫu (unit test và integration test) | Một luồng xuyên module           |
| 4–6  | Làm MVP song song, tích hợp hằng ngày; module chưa xong thì bên dùng chạy với bản giả của contract                                                                                                                            | **Mốc: demo end-to-end**     |
| 7–8  | Hoàn thiện (video bậc 4, nhân bản khóa, báo cáo, chứng chỉ); thử tắt worker, event trùng, cập nhật đồng thời                                                                                                              | MVP hoàn chỉnh                    |
| 9–10 | Load test, hoàn thiện tài liệu, tập vấn đáp                                                                                                                                                                                         | Sẵn sàng bảo vệ                 |

Họp ngắn mỗi tuần để review PR chéo và cập nhật ADR. Nếu tuần 6 chưa demo được: bỏ mục Mở rộng, rồi video bậc 4 (cần giảng viên đồng ý). Không giữ tính năng chỉ để giữ pattern.

**Không được cắt:** ranh giới module và test kiến trúc; event có gửi lại và xử lý trùng; worker video chạy lại không tạo trùng; link xem có hạn; phân quyền theo khóa; optimistic locking; tự lưu và tự nộp bài; unit test, load test, ADR, sơ đồ.

## 8. Dùng Claude Code và chuẩn bị vấn đáp

Nguyên tắc: nhóm tự thiết kế, Claude Code viết code theo thiết kế đó. Khi vấn đáp, nhóm bảo vệ thiết kế của mình chứ không phải code do AI sinh ra.

**Quy trình cho mỗi pattern:**

1. Tự vẽ class diagram và viết vài dòng về vấn đề cần giải quyết trong `docs/patterns/`.
2. Giao Claude Code sinh code theo diagram, kèm unit test.
3. Tự đọc lại toàn bộ code. Chỗ nào không giải thích được thì hỏi Claude hoặc viết lại.
4. Viết đoạn code “before” (khi chưa dùng pattern) để so sánh lúc trình bày.
5. Review chéo qua pull request trước khi merge.

**Thiết lập Claude Code cho cả nhóm:**

- Đặt `CLAUDE.md` ở gốc repo, ghi quy tắc ở mục 3 và 6.
- Mỗi người làm trên nhánh riêng, tránh xung đột.
- Lưu lại các prompt quan trọng để trình bày cách nhóm dùng AI nếu được hỏi.

**Câu hỏi vấn đáp thường gặp:**

- Vì sao chọn Modular Monolith mà không chọn microservices? Khi nào thì nên tách?
- Clean Architecture khác Layered Architecture truyền thống ở điểm nào? Dependency Inversion thể hiện ở đâu trong code?
- Chỉ vào code: pattern X nằm ở đâu, nếu bỏ đi thì hỏng gì?
- Thêm một loại bài học (hoặc cách chấm, kênh thông báo) mới thì phải sửa những file nào?
- 200 người cùng xem video, và một giảng viên upload video 1 GB, thì hệ thống xử lý ra sao?
- Học viên đang làm bài thì rớt mạng thì luồng khôi phục chạy thế nào?
- Phần nào do Claude Code viết, phần nào nhóm tự quyết định?

**Câu hỏi sâu về backend:**

- Chấm điểm và cập nhật tiến độ có cùng transaction không? Nếu không thì đảm bảo nhất quán thế nào?
- Hai request cùng cập nhật tiến độ một học viên thì xử lý ra sao?
- Worker xử lý video chạy lại thì có tạo trùng file không?
- Cache nằm ở đâu, khi giảng viên sửa bài thì xóa thế nào?
- Module nhận event bị lỗi thì event có mất không?

**Demo:** kịch bản end-to-end khoảng 5 phút trên web, kèm Postman collection (giảng viên tạo khóa, upload video → học viên học, bài sau tự mở khóa → làm bài kiểm tra, rớt mạng rồi khôi phục → giảng viên chấm bài tập → nhận chứng chỉ), và một lần thêm loại bài học mới trước mặt giảng viên để chứng minh Open/Closed. Chuẩn bị sẵn video đã chuyển mã; khi demo chỉ upload clip khoảng 1 phút.

## 9. Điểm cần chốt

| # | Câu hỏi                                                                        | Bản này đang giả định                               |
| - | -------------------------------------------------------------------------------- | --------------------------------------------------------- |
| 1 | Dùng Spring Boot hay NestJS? Mấy người đã làm Spring Boot?                | Spring Boot                                               |
| 2 | Giảng viên có bắt buộc số lượng pattern tối thiểu? | Không; nhóm chỉ dùng pattern phù hợp. **Cần xác nhận với giảng viên** |
| 3 | Giảng viên có bắt buộc realtime?                                            | Không; realtime ở mức Mở rộng                        |
| 4 | Giảng viên có yêu cầu microservices hay mẫu tài liệu kiến trúc riêng? | Không                                                    |
| 5 | Máy demo có CPU, RAM thế nào?                                                | Chưa biết; cần đo FFmpeg và k6 trên máy thật      |
| 6 | Còn đủ 10 tuần không?                                                       | Còn đủ                                                 |
