package com.lms.learning.application.port.out;

import java.time.Instant;
import java.util.UUID;

public interface CertificateRenderer {

    record Certificate(UUID code, String studentName, String courseTitle, Instant completedAt) {}

    /** Trả về file PDF một trang. */
    byte[] render(Certificate certificate);
}
