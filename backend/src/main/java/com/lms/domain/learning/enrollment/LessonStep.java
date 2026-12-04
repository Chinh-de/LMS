package com.lms.domain.learning.enrollment;

import java.time.Instant;
import java.util.UUID;

/** Một bài trên lộ trình, theo thứ tự trong khóa. {@code availableFrom} null: không hẹn ngày mở. */
public record LessonStep(UUID lessonId, Instant availableFrom) {
}
