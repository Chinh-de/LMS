package com.lms.application.event.media;

import com.lms.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

public record MediaReady(UUID eventId, Instant occurredAt, UUID assetId, UUID courseId)
        implements IntegrationEvent {
}
