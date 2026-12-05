package com.lms.application.query.learning;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Ai có mã chứng chỉ cũng kiểm tra được chứng chỉ là thật. Không trả email hay mã người dùng. */
public interface VerifyCertificate {

    record Result(String studentName, String courseTitle, Instant completedAt) {}

    /** Rỗng nếu mã không tồn tại hoặc lượt học chưa hoàn thành. */
    Optional<Result> verify(UUID code);
}
