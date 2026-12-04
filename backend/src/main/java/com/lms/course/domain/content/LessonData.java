package com.lms.course.domain.content;

import com.lms.shared.kernel.DomainException;

import java.util.Map;
import java.util.UUID;

/** Hàm kiểm tra dùng chung giữa các loại bài. */
final class LessonData {

    private LessonData() {
    }

    static String required(Map<String, String> data, String key) {
        var value = data.get(key);
        if (value == null || value.isBlank()) {
            throw invalid("Thiếu trường " + key);
        }
        return value;
    }

    static String uuid(Map<String, String> data, String key) {
        var value = required(data, key);
        try {
            return UUID.fromString(value).toString();
        } catch (IllegalArgumentException e) {
            throw invalid("Trường " + key + " không phải mã hợp lệ");
        }
    }

    static DomainException invalid(String message) {
        return new DomainException("invalid_lesson_content", message);
    }
}
