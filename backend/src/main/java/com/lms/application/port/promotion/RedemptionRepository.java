package com.lms.application.port.promotion;

import java.time.Instant;
import java.util.UUID;

/** Lượt dùng mã, ghi khi thanh toán xong. */
public interface RedemptionRepository {

    record Redemption(UUID orderId, UUID couponId, UUID userId, UUID courseId, Instant redeemedAt) {}

    long countByCoupon(UUID couponId);

    boolean hasRedeemed(UUID couponId, UUID userId);

    /** Đơn đã có lượt dùng thì bỏ qua: một {@code orderId} chỉ ghi một lượt. */
    void add(Redemption redemption);
}
