package com.lms.domain.course.content;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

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
