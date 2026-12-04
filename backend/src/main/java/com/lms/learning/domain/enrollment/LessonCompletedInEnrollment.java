package com.lms.learning.domain.enrollment;

import com.lms.shared.kernel.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record LessonCompletedInEnrollment(UUID lessonId, int progressPercent, Instant occurredAt)
        implements DomainEvent {
}
