package com.lms.application.usecase.payment;

import java.util.UUID;

/** Chỉ cho cổng `fake`: tự ký webhook rồi đi qua đúng luồng {@link ProcessPaymentWebhook}. */
public interface SimulatePayment {

    record Command(UUID userId, UUID orderId, boolean success) {}

    OrderView execute(Command command);
}
