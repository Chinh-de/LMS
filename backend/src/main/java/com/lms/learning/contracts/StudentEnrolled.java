package com.lms.learning.contracts;

import com.lms.shared.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

public record StudentEnrolled(UUID eventId, Instant occurredAt, UUID studentId, UUID courseId)
        implements IntegrationEvent {
}
