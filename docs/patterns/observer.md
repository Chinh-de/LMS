# Observer: integration event giữa các module

## Vấn đề
Học viên hoàn thành bài thì số liệu, thông báo ở module engagement phải cập nhật. Nếu learning gọi thẳng
engagement thì có vòng phụ thuộc, mỗi bên nhận mới lại phải sửa use case, và lỗi thống kê làm hỏng việc học.

## Vai trò
| Vai trò GoF | Trong dự án |
| --- | --- |
| Subject | Cơ chế event của Spring, sau port `EventPublisher` |
| Observer | Listener có `@ApplicationModuleListener` |
| Thông điệp | Record trong `contracts` của module phát |

## Mã

### 1. Nơi phát không biết ai nghe
`backend/src/main/java/com/lms/learning/application/usecase/CompleteLessonUseCase.java`

```java
@Override
public Result execute(Command command) {
    return unitOfWork.execute(() -> {
        var open = OpenLesson.load(enrollments, outlines, command.studentId(),
                command.enrollmentId(), command.lessonId(), clock.instant());
        var enrollment = open.enrollment();
        // Bài video chỉ hoàn thành qua việc xem đủ (RecordWatch)
        if ("VIDEO".equals(open.lesson().type()) && !enrollment.hasCompleted(command.lessonId())) {
            throw new DomainException("video_not_watched", "Hãy xem đủ video để hoàn thành bài này");
        }
        // Bài kiểm tra chỉ hoàn thành khi được chấm đạt (CompleteQuizLessons)
        if ("QUIZ".equals(open.lesson().type()) && !enrollment.hasCompleted(command.lessonId())) {
            throw new DomainException("quiz_not_passed", "Hãy làm bài kiểm tra đạt để hoàn thành bài này");
        }
        var lessonIds = CoursePath.lessonIds(open.outline());
        boolean wasCompleted = enrollment.hasCompleted(command.lessonId());
        enrollment.completeLesson(command.lessonId(), lessonIds, clock);
        if (!wasCompleted) {
            enrollments.save(enrollment);
            ProgressEvents.publish(enrollment, publisher);
        }
        return new Result(enrollment.progressPercent(lessonIds));
    });
}
```

### 2. Cài đặt của port phát event
`backend/src/main/java/com/lms/shared/infrastructure/SpringEventPublisher.java`

```java
@Override
public void publish(Collection<? extends IntegrationEvent> events) {
    // Ngoài transaction thì listener giao dịch không chạy và event bị mất âm thầm
    if (!TransactionSynchronizationManager.isActualTransactionActive()) {
        throw new IllegalStateException("Events must be published inside a unit of work");
    }
    events.forEach(delegate::publishEvent);
}
```

Phát ngoài transaction bị chặn ngay, vì event khi đó sẽ mất mà không ai biết.

### 3. Bên nghe
`backend/src/main/java/com/lms/engagement/presentation/event/LearningEventsListener.java`

```java
/**
 * Observer: module learning không biết engagement tồn tại. {@code id} cố định để event
 * chưa xử lý vẫn tìm được listener sau khi đổi tên class hoặc phương thức.
 */
@Component
class LearningEventsListener {

    private final ProjectEnrollmentUseCase projectEnrollment;
    private final ProjectLessonCompletionUseCase projectCompletion;

    LearningEventsListener(ProjectEnrollmentUseCase projectEnrollment,
                           ProjectLessonCompletionUseCase projectCompletion) {
        this.projectEnrollment = projectEnrollment;
        this.projectCompletion = projectCompletion;
    }

    @ApplicationModuleListener(id = "engagement.on-student-enrolled")
    void on(StudentEnrolled event) {
        projectEnrollment.execute(event.eventId(), event.courseId());
    }

    @ApplicationModuleListener(id = "engagement.on-lesson-completed")
    void on(LessonCompleted event) {
        projectCompletion.execute(event.eventId(), event.courseId());
    }
}
```

## Khác Observer kinh điển
Giao nhận bất đồng bộ sau khi commit và được lưu lại để gửi lại (ADR-0006), nên bên nghe phải idempotent.
Thêm bên nghe là thêm một listener, không sửa module phát.

**Bằng chứng:** `WalkingSkeletonIT`, `EventReliabilityIT`.
