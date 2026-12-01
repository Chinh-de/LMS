# Observer: đang dùng

**Bối cảnh:** khi học viên đăng ký hoặc hoàn thành bài, module Engagement phải cập nhật số liệu; sau này còn gửi thông báo.

**Vấn đề với cách đơn giản hơn:** nếu `CompleteLessonUseCase` gọi thẳng Engagement thì Learning phụ thuộc mọi bên quan tâm, tạo vòng phụ thuộc, và lỗi ở phần thống kê làm hỏng việc hoàn thành bài.

**Cách áp dụng:** Learning phát `LessonCompleted`, `StudentEnrolled` (trong `learning/contracts`) qua `EventPublisher`. `LearningEventsListener` đăng ký nhận. Spring đóng vai trò subject, nên nhóm không tự viết danh sách observer.

```
CompleteLessonUseCase ──publish──► EventPublisher ──► LearningEventsListener ──► ProjectLessonCompletionUseCase
```

**Before** (không áp dụng):

```java
enrollments.save(enrollment);
courseStats.addCompletedLesson(courseId);   // Learning phải biết Engagement
notifications.send(studentId);              // thêm bên nhận là phải sửa use case
```

**After:** `publisher.publish(events);`. Thêm bên nhận là thêm listener, không sửa Learning.

**Khác Observer kinh điển:** giao nhận bất đồng bộ sau khi commit, có lưu publication để gửi lại, nên consumer phải idempotent.

**Khi không dùng:** cần câu trả lời ngay (dùng query trong `contracts`).

**Bằng chứng:** `WalkingSkeletonIT`, `EventReliabilityIT`.
