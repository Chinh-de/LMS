package com.lms.course.domain.content;

import com.lms.shared.kernel.DomainException;

import java.util.List;
import java.util.Map;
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
        var type = byCode.get(code);
        if (type == null) {
            throw new DomainException("unknown_lesson_type", "Loại bài học không được hỗ trợ");
        }
        return new LessonContent(code, type.validate(data == null ? Map.of() : data));
    }
}
