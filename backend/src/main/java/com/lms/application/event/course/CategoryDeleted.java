package com.lms.application.event.course;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

/** Quản trị viên xóa danh mục. */
public record CategoryDeleted(UUID eventId, Instant occurredAt, UUID actorId, String name)
        implements IntegrationEvent {
}
