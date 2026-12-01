package com.lms.learning.domain.enrollment;

import com.lms.shared.kernel.DomainEvent;

import java.time.Instant;

public record EnrolledInCourse(Instant occurredAt) implements DomainEvent {
}
