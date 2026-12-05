package com.lms.domain.course.content;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

class QuizLessonType implements LessonType {

    @Override
    public String code() {
        return "QUIZ";
    }

    @Override
    public Map<String, String> validate(Map<String, String> data) {
        return Map.of("quizId", LessonData.uuid(data, "quizId"));
    }

    @Override
    public Optional<UUID> quiz(Map<String, String> data) {
        return Optional.of(UUID.fromString(data.get("quizId")));
    }
}
