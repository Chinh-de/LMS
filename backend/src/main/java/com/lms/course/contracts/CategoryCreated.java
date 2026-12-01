package com.lms.course.contracts;

import com.lms.shared.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

/** Quản trị viên tạo danh mục. */
public record CategoryCreated(UUID eventId, Instant occurredAt, UUID actorId, String name)
        implements IntegrationEvent {
}
