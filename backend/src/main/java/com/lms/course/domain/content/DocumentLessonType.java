package com.lms.course.domain.content;

import java.util.Map;

class DocumentLessonType implements LessonType {

    @Override
    public String code() {
        return "DOCUMENT";
    }

    @Override
    public Map<String, String> validate(Map<String, String> data) {
        return Map.of("assetId", LessonData.uuid(data, "assetId"));
    }
}
