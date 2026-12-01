package com.lms.engagement.application.port;

import java.util.Optional;
import java.util.UUID;

public interface EmailOutbox {

    record Email(UUID id, String address, String subject, String body) {}

    void enqueue(Email email);

    /**
     * Khóa một email chưa gửi, đã đến lượt thử và còn lượt thử, đến hết transaction. Worker khác bỏ qua
     * dòng đang khóa nên không gửi trùng.
     */
    Optional<Email> claimNext();

    void markSent(UUID id);

    /** Lùi lần thử kế tiếp; quá số lần cho phép thì giữ lại để xem, không thử nữa. */
    void markFailed(UUID id, String error);
}
