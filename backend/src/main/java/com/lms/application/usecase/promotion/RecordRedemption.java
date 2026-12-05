package com.lms.application.usecase.promotion;

import java.util.UUID;

/** Ghi một lượt dùng mã khi đơn đã thanh toán. */
public interface RecordRedemption {

    /** {@code couponCode} null nếu đơn không dùng mã. */
    record Command(UUID eventId, UUID orderId, UUID userId, UUID courseId, String couponCode) {}

    void execute(Command command);
}
