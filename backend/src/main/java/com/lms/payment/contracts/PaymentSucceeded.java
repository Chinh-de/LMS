package com.lms.payment.contracts;

import com.lms.shared.kernel.IntegrationEvent;

import java.time.Instant;
import java.util.UUID;

/** {@code couponCode} là null nếu đơn không dùng mã. {@code amountVnd} là số tiền thực trả. */
public record PaymentSucceeded(UUID eventId, Instant occurredAt, UUID orderId, UUID userId, UUID courseId,
                               long amountVnd, String couponCode) implements IntegrationEvent {
}
