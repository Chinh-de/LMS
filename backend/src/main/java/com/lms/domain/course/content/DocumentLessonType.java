package com.lms.domain.course.content;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

class DocumentLessonType implements LessonType {

    @Override
    public String code() {
        return "DOCUMENT";
    }

    @Override
    public Map<String, String> validate(Map<String, String> data) {
        return Map.of("assetId", LessonData.uuid(data, "assetId"));
    }

    @Override
    public Optional<AssetReference> asset(Map<String, String> data) {
        return Optional.of(new AssetReference(UUID.fromString(data.get("assetId")), false));
    }
}
