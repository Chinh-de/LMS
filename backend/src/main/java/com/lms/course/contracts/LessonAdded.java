package com.lms.course.contracts;

import com.lms.shared.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

/** Bài mới được thêm vào một khóa đã xuất bản. */
public record LessonAdded(UUID eventId, Instant occurredAt, UUID courseId, UUID lessonId, String title)
        implements IntegrationEvent {
}
