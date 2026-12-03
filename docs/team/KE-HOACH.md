# Kế hoạch làm lại trong một tuần (03–10/12/2026)

Hệ thống đầy đủ được giữ ở tag `reference-v1`. Nhóm làm lại để mỗi người sở hữu và bảo vệ được một module.
Quy trình: `CONTRIBUTING.md` (người), `AGENTS.md` (agent). Contract: `docs/contracts/`.

## Phân công
Mỗi người làm trọn module của mình: domain, API, schema và màn hình web.

| Người | Module | Việc chung | Review chéo |
| --- | --- | --- | --- |
| Phúc @minucedev (trưởng nhóm) | shared, identity, learning | event và outbox, test kiến trúc, tích hợp | course |
| Huy @HuyTrieuNg | course | quy ước CSDL, Flyway | learning, shared |
| Định @Chinh-de | media | worker, Docker Compose, k6, AI adapter | engagement |
| Phong @LeTrungPhong | assessment | Postman collection | media |
| Mirinda @NSM177 | engagement | CI, khung web, design system, giao diện quản trị, e2e | assessment, identity |

## Không ai chờ ai
- Nền móng (`shared/`, `pom.xml`, test kiến trúc, `infra/`, CI, khung web) và **`contracts/` của mọi module**
  lấy nguyên từ `reference-v1`, kèm một stub cho mỗi contract. App chạy được ngay từ đầu.
- Chủ module thay stub bằng bản thật trong module của mình; bên dùng không sửa gì.
- Contract đóng băng: chỉ được thêm, qua issue `contract-change` có bên dùng duyệt.
- REST giữ đường dẫn và JSON như `infra/demo/lms.postman_collection.json`.
- Mỗi PR chỉ chạm một module. Chỗ duy nhất chạm nhiều module là test tích hợp xuyên module, do Phúc giữ.

## Lịch
| Ngày | Việc | Mốc |
| --- | --- | --- |
| Th 5 03/12 | Quy trình, công cụ, issue, PR reset | Repo sẵn sàng |
| Th 6 04/12 | Lát dọc đầu tiên của từng module | **D1** |
| Th 7–CN 05–06/12 | Xong MVP backend, thay hết stub | **D3**: `WalkingSkeletonIT` xanh với bản thật |
| Th 2 07/12 | Màn hình web | **D4**: demo chạy trên web |
| Th 3 08/12 | Mở rộng: video 360p và multipart, AI, nhân bản khóa, báo cáo; thử tắt worker, event trùng | **D5** |
| Th 4 09/12 | k6, `docs/patterns`, sửa lỗi; đóng băng code 18:00 | **D6** |
| Th 5 10/12 | Tập vấn đáp: mỗi người giải thích module mình và module review chéo | Bảo vệ |

Nhịp mỗi ngày: đồng bộ 9:00, review lúc 13:00 và 18:00, `main` phải xanh lúc 22:00.

Nếu trễ, cắt theo thứ tự: AI → video bậc 4 → nhân bản khóa → báo cáo Excel. Không cắt các mục "Không được cắt"
trong đặc tả mục 7.

## Backlog
Mỗi issue có tiêu chí chấp nhận, tham chiếu và dự kiến chia PR. Bắt đầu một issue: `/start-task <số>`.
Trong mỗi người, làm theo thứ tự từ trên xuống.

**Phúc** (@minucedev)

| # | Việc | Mốc |
| --- | --- | --- |
| #4 | identity: đăng ký, đăng nhập JWT, /auth/me | D1 |
| #5 | identity: CurrentUserProvider, UserDirectory, UserPermissions bản thật | D1 |
| #8 | learning: đăng ký khóa (miễn phí, mã lớp), hủy đăng ký | D1 |
| #9 | learning: hoàn thành bài (use case mẫu CompleteLessonUseCase) | D1 |
| #6 | identity: quản trị tài khoản (lọc, khóa, đổi vai trò, đặt lại mật khẩu) | D3 |
| #7 | identity: chỉnh quyền vai trò (ADR-0012), hồ sơ, đổi mật khẩu | D3 |
| #10 | learning: lưu vị trí xem, đủ 80% video thì hoàn thành | D3 |
| #11 | learning: luật mở bài (Chain of Responsibility) và % hoàn thành | D3 |
| #12 | learning: nghe QuizGraded; cài SPI CourseStudents, QuizAccessPolicy, MediaAudience, MediaContributorPolicy | D3 |
| #16 | tích hợp: WalkingSkeletonIT với bản thật | D3 |
| #14 | web: đăng nhập, đăng ký, tài khoản | D4 |
| #15 | web: học bài (đề cương, xem bài), khóa của tôi | D4 |
| #13 | learning: chứng chỉ PDF | D5 |

**Huy** (@HuyTrieuNg)

| # | Việc | Mốc |
| --- | --- | --- |
| #17 | course: tạo, sửa khóa, chương, bài (Composite) và CourseOutlineQuery thật | D1 |
| #18 | course: registry loại bài, 4 loại (Factory Method) và LessonContentQuery | D3 |
| #19 | course: thứ tự bài, đính kèm, hạn mở bài | D3 |
| #20 | course: xuất bản, ẩn, giới thiệu khóa, CourseSummaryQuery, CourseEnrollmentPolicy | D3 |
| #21 | course: thành viên khóa và quyền trong khóa (ADR-0009) | D3 |
| #22 | course: danh mục, môn, lớp; tìm và lọc khóa công khai | D3 |
| #24 | web: danh mục khóa, trang giới thiệu khóa | D4 |
| #25 | web: soạn khóa (khóa, chương, bài, thành viên, cài đặt) | D4 |
| #23 | course: nhân bản khóa (Prototype) | D5 |

**Định** (@Chinh-de)

| # | Việc | Mốc |
| --- | --- | --- |
| #26 | media: upload trực tiếp bằng link ký (start, complete) | D1 |
| #27 | media: hàng đợi chuyển mã trên PostgreSQL (skip locked, lease, thử lại) | D1 |
| #28 | media: FFmpeg ra HLS 720p (Template Method), MediaReady | D3 |
| #29 | media: phát bằng playlist ký sẵn có hạn (ADR-0008) | D3 |
| #30 | media: bài YouTube, ảnh, PDF, PublicImageLinks | D3 |
| #34 | web: upload asset, trình phát HLS và YouTube | D4 |
| #31 | media: bậc 4 - thêm 360p và upload multipart | D5 |
| #32 | shared/ai: port TextGenerator, adapter Claude và Gemini, hạn mức (ADR-0011) | D5 |
| #33 | infra: k6 đo tải và kịch bản kill worker | D6 |

**Phong** (@LeTrungPhong)

| # | Việc | Mốc |
| --- | --- | --- |
| #35 | assessment: ngân hàng câu hỏi 4 loại | D1 |
| #36 | assessment: đề theo ma trận (Builder), đảo câu, QuizCatalog | D3 |
| #37 | assessment: bắt đầu lần làm, tự lưu | D3 |
| #38 | assessment: nộp bài, chấm (Strategy), QuizGraded | D3 |
| #39 | assessment: tự nộp khi hết giờ, lịch sử làm bài, CourseScores | D3 |
| #40 | assessment: bài tập nộp file, chấm, nhận xét, hoàn tác (Command) | D3 |
| #43 | web: ngân hàng câu hỏi, soạn đề | D4 |
| #44 | web: làm bài, lịch sử, bài tập, chấm bài | D4 |
| #41 | assessment: nhắc hạn bài tập (AssignmentDueSoon) | D5 |
| #42 | assessment: AI soạn câu hỏi nháp, nhận xét bài làm | D5 |
| #45 | Postman collection đồng bộ với REST mới | D6 |

**Mirinda** (@NSM177)

| # | Việc | Mốc |
| --- | --- | --- |
| #3 | web: khung sau reset (routes, shell, RequirePermission, trang chủ tạm) | D1 |
| #46 | engagement: listener thống kê khóa idempotent | D1 |
| #47 | engagement: hỏi đáp theo bài | D3 |
| #48 | engagement: thông báo trong app (NotificationChannel) | D3 |
| #49 | engagement: email qua Mailpit | D3 |
| #50 | engagement: nhật ký quản trị từ event | D3 |
| #53 | web: trang quản trị (tài khoản, phân quyền, danh mục, nhật ký, tổng quan) | D4 |
| #54 | web: hỏi đáp, thông báo, báo cáo | D4 |
| #51 | engagement: báo cáo PDF và Excel (ReportRenderer) | D5 |
| #52 | engagement: tổng quan quản trị, tổng quan giảng viên, AI nhận xét báo cáo | D5 |
| #55 | e2e Playwright: kịch bản demo | D5 |
