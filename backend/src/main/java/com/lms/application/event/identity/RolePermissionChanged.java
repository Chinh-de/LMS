package com.lms.application.event.identity;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

/** Quản trị viên cấp hoặc thu một quyền của vai trò hệ thống. */
public record RolePermissionChanged(UUID eventId, Instant occurredAt, UUID actorId, String role,
                                    String permission, boolean granted) implements IntegrationEvent {
}
