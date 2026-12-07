package com.lms.infrastructure.payment;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentGatewayConfigTest {

    private static final String WEB = "http://localhost:5173";

    @Test
    void emptyGatewayMeansDisabledInAnyProfile() {
        assertThat(PaymentGatewayConfig.create("", "", WEB, false)).isInstanceOf(DisabledPaymentGateway.class);
        assertThat(PaymentGatewayConfig.create("  ", "x", WEB, true)).isInstanceOf(DisabledPaymentGateway.class);
    }

    @Test
    void fakeOnlyStartsInDevOrDemo() {
        assertThat(PaymentGatewayConfig.create("fake", "dev-webhook-secret", WEB, true))
                .isInstanceOf(FakePaymentGateway.class);
        assertThatThrownBy(() -> PaymentGatewayConfig.create("fake", "dev-webhook-secret", WEB, false))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("dev hoặc demo");
    }

    @Test
    void fakeNeedsASecret() {
        assertThatThrownBy(() -> PaymentGatewayConfig.create("fake", "", WEB, true))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("webhook-secret");
    }

    @Test
    void stripeRefusesEmptyOrDevSecret() {
        assertThatThrownBy(() -> PaymentGatewayConfig.create("stripe", "", WEB, false))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("webhook-secret");
        assertThatThrownBy(() -> PaymentGatewayConfig.create("stripe", "dev-webhook-secret", WEB, true))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("webhook-secret");
    }

    @Test
    void stripeIsNotSupportedYetEvenWithARealSecret() {
        assertThatThrownBy(() -> PaymentGatewayConfig.create("stripe", "whsec_real", WEB, false))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("chưa hỗ trợ");
    }

    @Test
    void unknownGatewayStops() {
        assertThatThrownBy(() -> PaymentGatewayConfig.create("paypal", "s", WEB, true))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("paypal");
    }
}
