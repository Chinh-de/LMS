package com.lms.learning.application.port.in;

import java.util.UUID;

/** {@code code} là mã lớp, có thể null. */
public record EnrollRequestData(UUID studentId, UUID courseId, String code) {
}
