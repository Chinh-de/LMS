package com.lms.infrastructure.payment;

import com.lms.application.port.payment.PaymentGateway.InvalidSignatureException;
import com.lms.application.port.payment.PaymentGateway.Notification;
import com.lms.domain.payment.Order;
import com.lms.domain.payment.OrderStatus;
import com.lms.kernel.ConflictException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FakePaymentGatewayTest {

    private final FakePaymentGateway gateway = new FakePaymentGateway("http://web.test/", "secret-1");
    private final Notification notification = new Notification("evt-1", UUID.randomUUID(), true, 199_000);

    @Test
    void createsSessionPointingAtTheCheckoutPage() {
        var order = Order.restore(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), 199_000, 0, 199_000,
                null, OrderStatus.PENDING, "fake", null, Instant.now(), null, 0);

        var session = gateway.createSession(order);

        assertThat(session.gatewayRef()).isEqualTo("fake_" + order.id());
        assertThat(session.checkoutUrl())
                .isEqualTo("http://web.test/checkout/" + order.courseId() + "?orderId=" + order.id());
    }

    @Test
    void signedWebhookRoundTrips() {
        var signed = gateway.sign(notification);

        assertThat(gateway.parse(signed.body(), signed.headers())).isEqualTo(notification);
        assertThat(signed.headers()).containsKey("x-lms-signature");
    }

    @Test
    void rejectsTamperedBodyWrongSecretAndMissingSignature() {
        var signed = gateway.sign(notification);
        var tampered = signed.body().replace("199000", "1");

        assertThatThrownBy(() -> gateway.parse(tampered, signed.headers()))
                .isInstanceOf(InvalidSignatureException.class);
        assertThatThrownBy(() -> new FakePaymentGateway("http://web.test", "other").parse(signed.body(), signed.headers()))
                .isInstanceOf(InvalidSignatureException.class);
        assertThatThrownBy(() -> gateway.parse(signed.body(), Map.of())).isInstanceOf(InvalidSignatureException.class);
        assertThatThrownBy(() -> gateway.parse(signed.body(), new HashMap<>() {{ put("x-lms-signature", null); }}))
                .isInstanceOf(InvalidSignatureException.class);
    }

    @Test
    void disabledGatewayRefusesEverything() {
        var disabled = new DisabledPaymentGateway();
        var order = Order.restore(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), 1, 0, 1,
                null, OrderStatus.PENDING, "", null, Instant.now(), null, 0);

        assertThat(disabled.name()).isEmpty();
        assertThatThrownBy(() -> disabled.createSession(order)).isInstanceOf(ConflictException.class)
                .extracting("code").isEqualTo("payment_disabled");
        assertThatThrownBy(() -> disabled.parse("{}", Map.of())).isInstanceOf(InvalidSignatureException.class);
        assertThatThrownBy(() -> disabled.sign(notification)).isInstanceOf(UnsupportedOperationException.class);
    }
}
