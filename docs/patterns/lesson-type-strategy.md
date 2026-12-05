# Strategy: quy tắc dữ liệu theo loại bài

## Vấn đề
Bốn loại bài (video, bài đọc, tài liệu, bài kiểm tra) cần dữ liệu khác nhau: video có nguồn YouTube hoặc
file tải lên, bài đọc có Markdown, tài liệu có file, bài kiểm tra có mã bài kiểm tra. Kiểm tra tất cả trong
một hàm sẽ thành chuỗi `if` dài và khó thêm loại mới.

## Vai trò
| Vai trò GoF | Trong dự án |
| --- | --- |
| Strategy | `LessonType` |
| ConcreteStrategy | `VideoLessonType`, `ArticleLessonType`, `DocumentLessonType`, `QuizLessonType` |
| Context | `CourseContentUseCases` (thêm và sửa bài), `LessonAssets` (kiểm tra file và bài kiểm tra mà bài dùng) |
| Nơi chọn | `LessonTypes`, tra theo mã loại bài |

## Mã

### 1. Giao diện
`backend/src/main/java/com/lms/domain/course/content/LessonType.java`

```java
/** Quy tắc dữ liệu của một loại bài. Thêm loại mới: viết class mới và đăng ký vào {@link LessonTypes}. */
public interface LessonType {

    String code();

    /** Kiểm tra và trả về dữ liệu đã chuẩn hóa, chỉ gồm các khóa loại này dùng. */
    Map<String, String> validate(Map<String, String> data);

    /** File mà bài dùng, để kiểm tra quyền dùng file trước khi lưu. {@code data} đã qua {@link #validate}. */
    default Optional<AssetReference> asset(Map<String, String> data) {
        return Optional.empty();
    }

    /** Bài kiểm tra mà bài dùng. {@code data} đã qua {@link #validate}. */
    default Optional<UUID> quiz(Map<String, String> data) {
        return Optional.empty();
    }
}
```

### 2. Một loại bài
`backend/src/main/java/com/lms/domain/course/content/VideoLessonType.java`

```java
class VideoLessonType implements LessonType {

    private static final Pattern YOUTUBE_ID = Pattern.compile("[A-Za-z0-9_-]{11}");

    @Override
    public String code() {
        return "VIDEO";
    }

    @Override
    public Map<String, String> validate(Map<String, String> data) {
        var source = LessonData.required(data, "source");
        return switch (source) {
            case "YOUTUBE" -> {
                var id = LessonData.required(data, "youtubeId");
                if (!YOUTUBE_ID.matcher(id).matches()) {
                    throw LessonData.invalid("Mã video YouTube không hợp lệ");
                }
                yield Map.of("source", source, "youtubeId", id);
            }
            case "UPLOAD" -> Map.of("source", source, "assetId", LessonData.uuid(data, "assetId"));
            default -> throw LessonData.invalid("Nguồn video không được hỗ trợ");
        };
    }

    @Override
    public Optional<AssetReference> asset(Map<String, String> data) {
        // Video YouTube không có file trong kho nên không cần kiểm tra
        return Optional.ofNullable(data.get("assetId"))
                .map(id -> new AssetReference(UUID.fromString(id), true));
    }
}
```

### 3. Chọn loại
`backend/src/main/java/com/lms/domain/course/content/LessonTypes.java`

```java
/** Registry tra loại bài theo mã. */
public class LessonTypes {

    private final Map<String, LessonType> byCode;

    public LessonTypes(List<LessonType> types) {
        this.byCode = types.stream().collect(Collectors.toMap(LessonType::code, Function.identity()));
    }

    public static LessonTypes standard() {
        return new LessonTypes(List.of(new VideoLessonType(), new ArticleLessonType(),
                new DocumentLessonType(), new QuizLessonType()));
    }

    public LessonContent create(String code, Map<String, String> data) {
        return new LessonContent(code, type(code).validate(data == null ? Map.of() : data));
    }

    public Optional<AssetReference> assetOf(LessonContent content) {
        return type(content.type()).asset(content.data());
    }

    public Optional<UUID> quizOf(LessonContent content) {
        return type(content.type()).quiz(content.data());
    }

    private LessonType type(String code) {
        var type = byCode.get(code);
        if (type == null) {
            throw new DomainException("unknown_lesson_type", "Loại bài học không được hỗ trợ");
        }
        return type;
    }
}
```

## Lợi ích
Thêm loại bài là thêm một class và đăng ký trong `LessonTypes.standard()`; use case soạn bài không đổi.

`LessonAssets` không cần biết khóa `assetId` hay `quizId` nằm trong dữ liệu của loại nào.

**Bằng chứng:** `CourseAuthoringTest`, `LessonReferencesTest`.
