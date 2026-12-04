package com.lms.domain.learning.enrollment;

import com.lms.kernel.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record LessonCompletedInEnrollment(UUID lessonId, int progressPercent, Instant occurredAt)
        implements DomainEvent {
}
