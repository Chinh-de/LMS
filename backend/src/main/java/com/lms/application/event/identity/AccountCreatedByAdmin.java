package com.lms.application.event.identity;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

/** Quản trị viên tạo tài khoản. */
public record AccountCreatedByAdmin(UUID eventId, Instant occurredAt, UUID actorId, String email, String role)
        implements IntegrationEvent {
}
