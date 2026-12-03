# Module course

**Chủ:** Huy (@HuyTrieuNg). **Review chéo:** Phúc (@minucedev). Schema: `course`.

## Trách nhiệm
Khóa → chương → bài; 4 loại bài (video, bài đọc Markdown, tài liệu, bài kiểm tra); đính kèm và hạn mở bài; thứ tự
bài; xuất bản/ẩn; giới thiệu khóa; thành viên khóa (giảng viên, trợ giảng) và quyền trong khóa (ADR-0009);
danh mục, môn, lớp; tìm và lọc công khai; nhân bản khóa.

## Contract (đóng băng)
| Contract | Loại | Bên dùng |
| --- | --- | --- |
| `CourseOutlineQuery`, `CourseOutline`, `LessonRef` | query | learning |
| `CourseMembershipQuery`, `CourseRole` | query | learning, assessment, engagement |
| `CourseSummaryQuery`, `TaughtCourses` | query | learning, assessment, engagement |
| `LessonContentQuery`, `CourseEnrollmentPolicy`, `CourseAssetUsageQuery` | query | learning |
| `CourseStatistics` | query | engagement |
| `QuizCatalog` | SPI, assessment cài đặt | course |
| `CourseOutlineChanged` | event | learning |
| `LessonAdded` | event | engagement (thông báo) |
| `CategoryCreated`, `CategoryDeleted` | event | engagement (nhật ký) |

Course dùng: `MediaAssetQuery`, `PublicImageLinks`, `MediaUploadPolicy`; cài đặt `MediaAudience` của media.

## Bất biến
- Chỉ thành viên có `COURSE_MANAGE` sửa nội dung; giảng viên của khóa phải là tài khoản `INSTRUCTOR`.
- Người phụ trách khóa không đăng ký học chính khóa đó.
- Thêm loại bài bằng cách đăng ký thêm vào registry, không sửa `switch` (Factory Method, `docs/patterns/`).
- Nhân bản khóa tạo ID mới, dùng lại `assetId` (Prototype `Course.copy`).
- Đổi cây bài thì phát `CourseOutlineChanged` trong cùng transaction.

## Thứ tự làm
Tạo/sửa khóa + chương + bài (stub `CourseOutlineQuery` thành bản thật sớm nhất, learning cần) → registry loại bài
→ thứ tự, đính kèm, hạn mở → xuất bản/ẩn → thành viên → danh mục và tìm kiếm công khai → nhân bản.

Tham chiếu: `git ls-tree -r --name-only reference-v1 -- backend/src/main/java/com/lms/course`.
