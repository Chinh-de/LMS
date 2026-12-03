# Module learning

**Chủ:** Phúc (@minucedev). **Review chéo:** Huy (@HuyTrieuNg). Schema: `learning`.

## Trách nhiệm
Đăng ký khóa (miễn phí hoặc mã lớp), hủy đăng ký (giữ tiến độ); hoàn thành bài; lưu vị trí xem và tính đủ 80%
video; luật mở bài (xem đủ video, đạt bài kiểm tra trước, hạn mở); % hoàn thành; chứng chỉ PDF.

## Contract (đóng băng)
| Contract | Loại | Bên dùng |
| --- | --- | --- |
| `CourseParticipants` | query | engagement |
| `EnrollmentStatistics` | query | engagement |
| `StudentEnrolled`, `LessonCompleted`, `CourseCompleted` | event | engagement |
| cài đặt `CourseStudents`, `QuizAccessPolicy` (của assessment) | SPI | assessment |
| cài đặt `MediaAudience`, `MediaContributorPolicy` (của media) | SPI | media |

Learning nghe: `CourseOutlineChanged` (course), `QuizGraded` (assessment). Learning dùng query của course, media,
assessment, identity.

## Bất biến
- Bài video chỉ hoàn thành qua việc xem đủ; bài kiểm tra chỉ hoàn thành khi đạt (`QuizGraded`).
- Hoàn thành lần hai không phát event lần nữa.
- Hai request cùng cập nhật một enrollment: optimistic locking, không mất cập nhật.

## Việc chung
Event và outbox (`shared`), test kiến trúc, `WalkingSkeletonIT`, e2e demo.

## Thứ tự làm
Đăng ký → `CompleteLessonUseCase` (use case mẫu, viết đầu tiên) → vị trí xem + 80% → luật mở bài (Chain of
Responsibility) → nghe `QuizGraded`, `CourseOutlineChanged` → hủy đăng ký → chứng chỉ.

Tham chiếu: `git show reference-v1:backend/src/main/java/com/lms/learning/application/usecase/CompleteLessonUseCase.java`.
