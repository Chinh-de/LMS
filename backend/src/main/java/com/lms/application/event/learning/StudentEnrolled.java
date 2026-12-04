package com.lms.application.event.learning;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

public record StudentEnrolled(UUID eventId, Instant occurredAt, UUID studentId, UUID courseId)
        implements IntegrationEvent {
}
