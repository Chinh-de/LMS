package com.lms.application.port.promotion;

import java.util.UUID;

/** Lượt dùng mã, ghi khi thanh toán xong. */
public interface RedemptionRepository {

    long countByCoupon(UUID couponId);

    boolean hasRedeemed(UUID couponId, UUID userId);
}
