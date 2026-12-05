package com.lms.domain.learning.completion;

import com.lms.kernel.DomainException;

import java.util.Map;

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
