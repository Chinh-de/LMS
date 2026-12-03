# Module engagement

**Chủ:** Mirinda (@NSM177). **Review chéo:** Định (@Chinh-de). Schema: `engagement`.

## Trách nhiệm
Hỏi đáp theo bài; thông báo trong app (client lấy định kỳ) và email (Mailpit); thống kê khóa (bảng đọc cập nhật từ
event); báo cáo PDF và Excel; nhật ký quản trị từ event; tổng quan quản trị và giảng viên; nhận xét báo cáo bằng AI.

## Contract
Engagement không công bố contract; chỉ nghe và hỏi.

| Nghe event | Từ | Để làm |
| --- | --- | --- |
| `StudentEnrolled`, `LessonCompleted` | learning | thống kê khóa |
| `LessonAdded`, `AssignmentPublished`, `AssignmentDueSoon`, `AssignmentGraded`, `QuizGraded`, `CourseCompleted` | course, assessment, learning | thông báo |
| `AccountCreatedByAdmin`, `AccountRoleChanged`, `AccountPasswordReset`, `AccountLockChanged`, `RolePermissionChanged`, `CategoryCreated`, `CategoryDeleted` | identity, course | nhật ký |

Hỏi: `CourseMembershipQuery`, `CourseSummaryQuery`, `TaughtCourses`, `CourseStatistics`, `CourseParticipants`,
`EnrollmentStatistics`, `CourseScores`, `UserDirectory`, `UserStatistics`.

## Bất biến
- Mọi listener idempotent qua `IdempotentConsumer`; nhận event hai lần không đếm hai lần.
- Kênh thông báo qua `NotificationChannel`, định dạng báo cáo qua `ReportRenderer`: thêm kênh hay định dạng không
  sửa use case.

## Việc chung
CI (`.github/workflows/ci.yml`), khung web và design system, e2e Playwright, giao diện toàn bộ trang quản trị
(API thuộc identity và course).

## Thứ tự làm
Listener thống kê → hỏi đáp → thông báo trong app → email → nhật ký → báo cáo PDF/Excel → tổng quan → AI.

Tham chiếu: `git ls-tree -r --name-only reference-v1 -- backend/src/main/java/com/lms/engagement`.
