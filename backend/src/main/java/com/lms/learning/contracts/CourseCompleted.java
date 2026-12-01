package com.lms.learning.contracts;

import com.lms.shared.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

public record CourseCompleted(UUID eventId, Instant occurredAt, UUID enrollmentId, UUID studentId,
                              UUID courseId) implements IntegrationEvent {
}
