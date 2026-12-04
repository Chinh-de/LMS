package com.lms.engagement.domain;

import java.time.Instant;
import java.util.UUID;

public record Notification(UUID id, UUID recipientId, UUID courseId, String title, String body,
                           Instant createdAt) {
}
