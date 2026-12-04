package com.lms.application.event.identity;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

/** Quản trị viên đổi vai trò. */
public record AccountRoleChanged(UUID eventId, Instant occurredAt, UUID actorId, String email, String from, String to)
        implements IntegrationEvent {
}
