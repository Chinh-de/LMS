package com.lms.infrastructure.payment;

import com.lms.application.port.payment.PaymentGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/** Chọn cổng theo {@code lms.payment.gateway}; cấu hình nguy hiểm thì app không khởi động. */
@Configuration(proxyBeanMethods = false)
class PaymentGatewayConfig {

    static final String DEV_SECRET = "dev-webhook-secret";

    @Bean
    PaymentGateway paymentGateway(@Value("${lms.payment.gateway:}") String gateway,
                                  @Value("${lms.payment.webhook-secret:}") String webhookSecret,
                                  @Value("${lms.payment.web-url:http://localhost:5173}") String webUrl,
                                  Environment environment) {
        return create(gateway, webhookSecret, webUrl, environment.acceptsProfiles(Profiles.of("dev", "demo")));
    }

    /** Tách ra để test không cần dựng app. */
    static PaymentGateway create(String gateway, String webhookSecret, String webUrl, boolean devOrDemo) {
        return switch (gateway.strip()) {
            case "" -> new DisabledPaymentGateway();
            case "fake" -> {
                if (!devOrDemo) {
                    throw new IllegalStateException(
                            "lms.payment.gateway=fake chỉ được bật ở profile dev hoặc demo; tắt hoặc dùng cổng thật");
                }
                if (webhookSecret.isBlank()) {
                    throw new IllegalStateException("lms.payment.webhook-secret đang trống");
                }
                yield new FakePaymentGateway(webUrl, webhookSecret);
            }
            case "stripe" -> {
                if (webhookSecret.isBlank() || DEV_SECRET.equals(webhookSecret)) {
                    throw new IllegalStateException(
                            "lms.payment.gateway=stripe cần lms.payment.webhook-secret thật, không để trống hoặc "
                                    + DEV_SECRET);
                }
                throw new IllegalStateException("lms.payment.gateway=stripe chưa hỗ trợ trong đợt này");
            }
            default -> throw new IllegalStateException("lms.payment.gateway không hợp lệ: " + gateway);
        };
    }
}
