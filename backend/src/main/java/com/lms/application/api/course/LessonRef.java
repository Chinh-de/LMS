package com.lms.application.api.course;

import java.time.Instant;
import java.util.UUID;

/**
 * {@code position} là thứ tự trong cả khóa, bắt đầu từ 1.
 * {@code availableFrom} bằng null nghĩa là không hẹn ngày mở.
 */
public record LessonRef(UUID lessonId, int position, String title, UUID sectionId, String sectionTitle,
                        String type, Instant availableFrom) {
}
