package com.lms.application.event.assessment;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** {@code settledStudentIds}: đã nộp hoặc được gia hạn, không cần nhắc theo hạn chung. */
public record AssignmentDueSoon(UUID eventId, Instant occurredAt, UUID courseId, UUID assignmentId,
                                String title, Instant dueAt, Set<UUID> settledStudentIds)
        implements IntegrationEvent {
}
