# Strategy: luật hoàn thành bài theo loại bài

## Vấn đề
Mỗi loại bài hoàn thành theo cách riêng: bài đọc và tài liệu do học viên tự đánh dấu, video phải xem đủ 80%,
bài kiểm tra phải làm đạt. Trước đây ba use case cùng so chuỗi `"VIDEO"`, `"QUIZ"`, nên thêm một loại bài
(ví dụ bài tập phải được chấm) phải sửa rải rác nhiều nơi.

## Vai trò
| Vai trò GoF | Trong dự án |
| --- | --- |
| Strategy | `LessonCompletionRule` |
| ConcreteStrategy | `SelfMarkedCompletion`, `WatchedVideoCompletion`, `PassedQuizCompletion` |
| Context | `CompleteLessonUseCase`, `RecordWatchUseCase`, `QuizLessons` |
| Nơi chọn | `LessonCompletionRules.of(loại bài)` |

Không gộp vào `LessonType` của phần course: `LessonType` kiểm tra dữ liệu khi soạn bài, còn luật hoàn thành
thuộc việc học.

## Mã

### 1. Giao diện
`backend/src/main/java/com/lms/domain/learning/completion/LessonCompletionRule.java`

```java
/**
 * Luật hoàn thành bài của một loại bài (Strategy). Xem docs/patterns/lesson-completion-strategy.md.
 * Mỗi loại bài hoàn thành theo cách riêng: tự đánh dấu, xem đủ video, hay làm đạt bài kiểm tra.
 */
public interface LessonCompletionRule {

    /** Ném {@link com.lms.kernel.DomainException} nếu loại bài này không cho học viên tự đánh dấu. */
    void requireSelfCompletable();

    /** Bài được hoàn thành qua việc ghi nhận đoạn đã xem. */
    default boolean tracksWatching() {
        return false;
    }

    /** Bài được hoàn thành khi học viên đạt bài kiểm tra gắn với nó. */
    default boolean completedByQuiz() {
        return false;
    }
}
```

### 2. Các luật
`backend/src/main/java/com/lms/domain/learning/completion/WatchedVideoCompletion.java`

```java
/** Video chỉ hoàn thành khi xem đủ tỉ lệ, do {@code Enrollment.recordWatch} quyết định. */
class WatchedVideoCompletion implements LessonCompletionRule {

    @Override
    public void requireSelfCompletable() {
        throw new DomainException("video_not_watched", "Hãy xem đủ video để hoàn thành bài này");
    }

    @Override
    public boolean tracksWatching() {
        return true;
    }
}
```

`PassedQuizCompletion` tương tự với mã lỗi `quiz_not_passed`; `SelfMarkedCompletion` luôn cho phép.

### 3. Chọn luật
`backend/src/main/java/com/lms/domain/learning/completion/LessonCompletionRules.java`

```java
/** Chọn luật hoàn thành theo mã loại bài. Thêm loại bài mới: thêm một luật và một dòng ở đây. */
public final class LessonCompletionRules {

    private static final LessonCompletionRule SELF_MARKED = new SelfMarkedCompletion();

    private static final Map<String, LessonCompletionRule> BY_TYPE = Map.of(
            "ARTICLE", SELF_MARKED,
            "DOCUMENT", SELF_MARKED,
            "VIDEO", new WatchedVideoCompletion(),
            "QUIZ", new PassedQuizCompletion());

    private LessonCompletionRules() {
    }

    public static LessonCompletionRule of(String lessonType) {
        var rule = BY_TYPE.get(lessonType);
        if (rule == null) {
            throw new DomainException("unknown_lesson_type", "Loại bài học không được hỗ trợ");
        }
        return rule;
    }
}
```

### 4. Context chỉ hỏi luật
`backend/src/main/java/com/lms/application/usecase/learning/CompleteLessonUseCase.java`

```java
boolean wasCompleted = enrollment.hasCompleted(command.lessonId());
// Bài đã xong thì bấm lại vẫn trả kết quả, không hỏi lại luật của loại bài
if (!wasCompleted) {
    LessonCompletionRules.of(open.lesson().type()).requireSelfCompletable();
}
var lessonIds = CoursePath.lessonIds(open.outline());
```

## Lợi ích
Thêm loại bài là thêm một luật và một dòng trong `LessonCompletionRules`; các use case không đổi.

**Bằng chứng:** `LessonCompletionRulesTest`, `LearningUseCaseTest`.
