# Chain of Responsibility: điều kiện trước khi công khai khóa

## Vấn đề
Trước khi học viên thấy khóa, khóa phải qua nhiều điều kiện: có bài học, video tải lên đã chuyển mã xong, mọi bài kiểm tra sinh được đề. Câu hỏi
có thể bị xóa sau khi tạo bài kiểm tra, nên nếu không kiểm tra lúc công khai thì học viên mới gặp lỗi khi bấm
làm bài. Mỗi điều kiện là một bước riêng, chạy theo thứ tự, và dừng ở bước đầu tiên không đạt để giảng viên
biết cần sửa gì.

## Vai trò
| Vai trò GoF | Trong dự án |
| --- | --- |
| Handler | `PublicationCheck` (giữ mắt xích kế tiếp, quyết định dừng hay chuyển tiếp) |
| ConcreteHandler | `HasLessonsCheck`, `VideosReadyCheck`, `QuizzesReadyCheck` |
| Client | `CourseVisibilityUseCases.publish` |
| Nơi dựng chuỗi | `CourseConfig` |

## Mã

### 1. Handler
`backend/src/main/java/com/lms/application/usecase/course/publication/PublicationCheck.java`

```java
/**
 * Một mắt xích trong chuỗi điều kiện trước khi công khai khóa (Chain of Responsibility).
 * Xem docs/patterns/publication-chain.md. Mắt xích không đạt thì ném lỗi và chuỗi dừng ở đó.
 */
public abstract class PublicationCheck {

    private PublicationCheck next;

    /** Nối {@code check} vào cuối chuỗi và trả về đầu chuỗi, để viết {@code a.then(b).then(c)}. */
    public PublicationCheck then(PublicationCheck check) {
        if (next == null) {
            next = check;
        } else {
            next.then(check);
        }
        return this;
    }

    public final void check(Course course) {
        verify(course);
        if (next != null) {
            next.check(course);
        }
    }

    protected abstract void verify(Course course);
}
```

### 2. Một mắt xích
`backend/src/main/java/com/lms/application/usecase/course/publication/QuizzesReadyCheck.java`

```java
/**
 * Mọi bài kiểm tra trong khóa phải sinh được đề. Câu hỏi có thể bị xóa sau khi tạo bài kiểm tra,
 * nên kiểm tra lại ở đây để học viên không gặp lỗi khi bấm làm bài.
 */
public class QuizzesReadyCheck extends PublicationCheck {

    private final LessonTypes lessonTypes;
    private final QuizReadiness readiness;

    public QuizzesReadyCheck(LessonTypes lessonTypes, QuizReadiness readiness) {
        this.lessonTypes = lessonTypes;
        this.readiness = readiness;
    }

    @Override
    protected void verify(Course course) {
        for (var lesson : course.activeLessons()) {
            var quizId = lessonTypes.quizOf(lesson.content());
            if (quizId.isPresent() && !readiness.canBuildPaper(quizId.get())) {
                throw new DomainException("quiz_not_ready", "Bài kiểm tra của bài \"" + lesson.title()
                        + "\" chưa đủ câu hỏi trong ngân hàng để sinh đề");
            }
        }
    }
}
```

### 3. Dựng chuỗi
`backend/src/main/java/com/lms/config/CourseConfig.java`

```java
// Điều kiện rẻ đứng trước; thêm điều kiện mới là nối thêm một mắt xích
var checks = new HasLessonsCheck()
                .then(new VideosReadyCheck(lessonTypes, media))
                .then(new QuizzesReadyCheck(lessonTypes, quizReadiness));
```

### 4. Client chỉ gọi đầu chuỗi
`backend/src/main/java/com/lms/application/usecase/course/CourseVisibilityUseCases.java`

```java
    change(actorId, courseId, course -> {
        publicationChecks.check(course);
        course.publish();
    });
}

```

## Lợi ích
Thêm điều kiện là viết một mắt xích và nối vào chuỗi trong `CourseConfig`; use case công khai khóa không đổi.
Thứ tự đặt điều kiện rẻ trước, điều kiện phải đọc ngân hàng câu hỏi sau.

**Bằng chứng:** `PublicationChainTest`.
