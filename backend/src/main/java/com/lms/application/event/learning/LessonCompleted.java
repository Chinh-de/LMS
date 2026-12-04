package com.lms.application.event.learning;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

public record LessonCompleted(UUID eventId, Instant occurredAt, UUID enrollmentId, UUID studentId,
                              UUID courseId, UUID lessonId, int progressPercent)
        implements IntegrationEvent {
}
