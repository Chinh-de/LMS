package com.lms.application.event.assessment;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

public record AssignmentPublished(UUID eventId, Instant occurredAt, UUID courseId, UUID assignmentId,
                                  String title, Instant dueAt) implements IntegrationEvent {
}
