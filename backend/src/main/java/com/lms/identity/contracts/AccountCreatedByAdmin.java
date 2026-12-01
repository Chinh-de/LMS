package com.lms.identity.contracts;

import com.lms.shared.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

/** Quản trị viên tạo tài khoản. */
public record AccountCreatedByAdmin(UUID eventId, Instant occurredAt, UUID actorId, String email, String role)
        implements IntegrationEvent {
}
