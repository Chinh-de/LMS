package com.lms.media.contracts;

import com.lms.shared.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

public record MediaReady(UUID eventId, Instant occurredAt, UUID assetId, UUID courseId)
        implements IntegrationEvent {
}
