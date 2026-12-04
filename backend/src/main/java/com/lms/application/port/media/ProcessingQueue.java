package com.lms.application.port.media;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Hàng đợi video cần xử lý. */
public interface ProcessingQueue {

    /** {@code attempt} bắt đầu từ 1. */
    record Job(UUID assetId, int attempt) {}

    /**
     * Nhận một video và giữ nó trong thời gian {@code lease}; worker khác không nhận trùng.
     * Hết hạn mà chưa xong (worker chết) thì video được nhận lại.
     */
    Optional<Job> claimNext(Duration lease, int maxAttempts);

    /** Video đã dùng hết lượt thử nhưng worker không kịp ghi kết quả. */
    List<UUID> findAbandoned(int maxAttempts);

    /** Trả video lại hàng đợi, chỉ nhận lại sau {@code delay}. */
    void release(UUID assetId, Duration delay);

    /** Đặt lại số lần thử. */
    void reset(UUID assetId);
}
