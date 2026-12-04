package com.lms.domain.learning.enrollment;

import com.lms.kernel.DomainEvent;

import java.time.Instant;

public record CourseCompletedInEnrollment(Instant occurredAt) implements DomainEvent {
}
