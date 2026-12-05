# Integration event

Mọi event là `record` trong `application/event/<nghiệp vụ>/` của bên phát, có `eventId` và `occurredAt`, ghi cùng transaction với dữ
liệu (outbox, ADR-0006), giao ít nhất một lần, không bảo đảm thứ tự. Bên nghe phải idempotent.

| Event | Phát bởi | Dữ liệu (ngoài `eventId`, `occurredAt`) | Bên nghe |
| --- | --- | --- | --- |
| `AccountCreatedByAdmin` | identity | `actorId`, `email`, `role` | engagement: nhật ký |
| `AccountRoleChanged` | identity | `actorId`, `email`, `from`, `to` | engagement: nhật ký |
| `AccountLockChanged` | identity | `actorId`, `email`, `locked` | engagement: nhật ký |
| `AccountPasswordReset` | identity | `actorId`, `email` | engagement: nhật ký |
| `RolePermissionChanged` | identity | `actorId`, `role`, `permission`, `granted` | engagement: nhật ký |
| `CategoryCreated` | course | `actorId`, `name` | engagement: nhật ký |
| `CategoryDeleted` | course | `actorId`, `name` | engagement: nhật ký |
| `CourseOutlineChanged` | course | `courseId` | learning: tính lại % hoàn thành |
| `LessonAdded` | course | `courseId`, `lessonId`, `title` | engagement: thông báo học viên |
| `MediaReady` | media | `assetId`, `courseId` | (chưa ai nghe) |
| `StudentEnrolled` | learning | `studentId`, `courseId` | engagement: thống kê |
| `LessonCompleted` | learning | `enrollmentId`, `studentId`, `courseId`, `lessonId`, `progressPercent` | engagement: thống kê |
| `CourseCompleted` | learning | `enrollmentId`, `studentId`, `courseId` | engagement: thông báo |
| `QuizGraded` | assessment | `studentId`, `courseId`, `quizId`, `scorePercent`, `gradePercent`, `passed` | learning: hoàn thành bài kiểm tra; engagement: thông báo |
| `QuizRulesChanged` | assessment | `courseId`, `quizId` | learning: tính lại bài kiểm tra đã đạt |
| `AssignmentPublished` | assessment | `courseId`, `assignmentId`, `title`, `dueAt` | engagement: thông báo |
| `AssignmentGraded` | assessment | `studentId`, `courseId`, `assignmentId`, `title`, `score`, `maxScore` | engagement: thông báo |
| `AssignmentDueSoon` | assessment (worker) | `courseId`, `assignmentId`, `title`, `dueAt`, `settledStudentIds` | engagement: nhắc học viên chưa nộp |
| `PaymentSucceeded` | payment | `orderId`, `userId`, `courseId`, `amountVnd`, `couponCode` | learning: ghi danh; promotion: ghi lượt dùng mã |

Thêm event mới: theo `/contract-change`, thêm một dòng vào bảng này trong cùng PR.
