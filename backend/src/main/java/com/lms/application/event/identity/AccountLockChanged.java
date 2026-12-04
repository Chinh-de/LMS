package com.lms.application.event.identity;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

/** Quản trị viên khóa hoặc mở tài khoản. */
public record AccountLockChanged(UUID eventId, Instant occurredAt, UUID actorId, String email, boolean locked)
        implements IntegrationEvent {
}
