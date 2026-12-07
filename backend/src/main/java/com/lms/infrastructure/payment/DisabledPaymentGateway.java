package com.lms.infrastructure.payment;

import com.lms.application.port.payment.PaymentGateway;
import com.lms.domain.payment.Order;
import com.lms.kernel.ConflictException;

import java.util.Map;

/** Khi {@code lms.payment.gateway} để trống: không tạo được đơn, mọi webhook bị từ chối. */
class DisabledPaymentGateway implements PaymentGateway {

    @Override
    public String name() {
        return "";
    }

    @Override
    public Session createSession(Order order) {
        throw new ConflictException("payment_disabled", "Thanh toán chưa được bật");
    }

    @Override
    public Notification parse(String body, Map<String, String> headers) {
        throw new InvalidSignatureException();
    }

    @Override
    public SignedWebhook sign(Notification notification) {
        throw new UnsupportedOperationException("Cổng thanh toán đang tắt");
    }
}
