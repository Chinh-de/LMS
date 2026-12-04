package com.lms.application.event.assessment;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

public record AssignmentGraded(UUID eventId, Instant occurredAt, UUID studentId, UUID courseId,
                               UUID assignmentId, String title, int score, int maxScore)
        implements IntegrationEvent {
}
