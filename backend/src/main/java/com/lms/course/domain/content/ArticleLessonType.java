package com.lms.course.domain.content;

import java.util.Map;

class ArticleLessonType implements LessonType {

    private static final int MAX_LENGTH = 100_000;

    @Override
    public String code() {
        return "ARTICLE";
    }

    @Override
    public Map<String, String> validate(Map<String, String> data) {
        var markdown = LessonData.required(data, "markdown");
        if (markdown.length() > MAX_LENGTH) {
            throw LessonData.invalid("Bài đọc quá dài");
        }
        return Map.of("markdown", markdown);
    }
}
