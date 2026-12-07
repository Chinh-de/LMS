package com.lms.application.usecase.payment;

import java.util.Map;

/**
 * Cổng gọi vào. Sai chữ ký thì ném {@code PaymentGateway.InvalidSignatureException}; gửi lặp chỉ ghi một lần;
 * sai số tiền thì không ghi PAID. Đơn và PaymentSucceeded ghi cùng transaction.
 */
public interface ProcessPaymentWebhook {

    /** {@code gateway} là phần cuối của đường dẫn; {@code headers} có tên viết thường. */
    record Command(String gateway, String body, Map<String, String> headers) {}

    void execute(Command command);
}
