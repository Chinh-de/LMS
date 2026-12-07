package com.lms.application.port.payment;

import com.lms.domain.payment.Order;
import com.lms.kernel.DomainException;

import java.util.Map;
import java.util.UUID;

/** Cổng thanh toán. Cổng giả lập (`fake`) trước, `stripe` sau. */
public interface PaymentGateway {

    /** Phiên thanh toán; {@code checkoutUrl} là nơi web đưa người mua đến. */
    record Session(String gatewayRef, String checkoutUrl) {}

    /** Kết quả đã xác thực từ một webhook. {@code eventId} giúp bỏ qua lần gửi lặp. */
    record Notification(String eventId, UUID orderId, boolean success, long amountVnd) {}

    /** Webhook đã ký, để {@code SimulatePayment} đi qua đúng luồng xử lý webhook. */
    record SignedWebhook(String body, Map<String, String> headers) {}

    /** Sai hoặc thiếu chữ ký: presentation đổi sang HTTP 400. */
    class InvalidSignatureException extends DomainException {
        public InvalidSignatureException() {
            super("invalid_signature", "Chữ ký webhook không hợp lệ");
        }
    }

    /** Tên cổng như trong {@code lms.payment.gateway}: fake, stripe. */
    String name();

    Session createSession(Order order);

    /** Kiểm chữ ký rồi đọc nội dung; ném {@link InvalidSignatureException} nếu sai. Không đụng vào CSDL. */
    Notification parse(String body, Map<String, String> headers);

    /** Chỉ cổng `fake` hỗ trợ; cổng khác ném UnsupportedOperationException. */
    SignedWebhook sign(Notification notification);
}
