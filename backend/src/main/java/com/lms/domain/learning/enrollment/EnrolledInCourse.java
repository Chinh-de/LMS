package com.lms.domain.learning.enrollment;

import com.lms.kernel.DomainEvent;

import java.time.Instant;

public record EnrolledInCourse(Instant occurredAt) implements DomainEvent {
}
