package com.lms.application.event.course;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

/** Nội dung người học nhìn thấy đã đổi: bên nghe nên đọc lại outline. */
public record CourseOutlineChanged(UUID eventId, Instant occurredAt, UUID courseId)
        implements IntegrationEvent {
}
