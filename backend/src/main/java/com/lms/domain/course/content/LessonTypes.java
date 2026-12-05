package com.lms.domain.course.content;

import com.lms.kernel.DomainException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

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
