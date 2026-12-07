package com.lms.application.usecase.payment;

import java.time.Instant;
import java.util.UUID;

/** Đơn như API trả ra. {@code status} là tên của OrderStatus. {@code couponCode} có thể null. */
public record OrderView(UUID id, UUID courseId, String courseTitle, long priceVnd, long discountVnd,
                        long amountVnd, String couponCode, String status, Instant createdAt) {
}
