package com.lms.course.domain.content;

import java.util.Map;

class QuizLessonType implements LessonType {

    @Override
    public String code() {
        return "QUIZ";
    }

    @Override
    public Map<String, String> validate(Map<String, String> data) {
        return Map.of("quizId", LessonData.uuid(data, "quizId"));
    }
}
