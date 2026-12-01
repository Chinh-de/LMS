package com.lms.shared.kernel;

import java.time.Instant;
import java.util.UUID;

/** Sự kiện công bố cho module khác; bản ghi cụ thể nằm trong {@code contracts} của module phát. */
public interface IntegrationEvent {

    UUID eventId();

    Instant occurredAt();
}
