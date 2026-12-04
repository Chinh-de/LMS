package com.lms.domain.course.content;

import java.util.Map;

public record LessonContent(String type, Map<String, String> data) {

    public LessonContent {
        data = Map.copyOf(data);
    }
}
