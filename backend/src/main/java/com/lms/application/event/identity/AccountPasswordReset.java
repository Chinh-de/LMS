package com.lms.application.event.identity;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

/** Quản trị viên đặt lại mật khẩu cho một tài khoản. */
public record AccountPasswordReset(UUID eventId, Instant occurredAt, UUID actorId, String email)
        implements IntegrationEvent {
}
