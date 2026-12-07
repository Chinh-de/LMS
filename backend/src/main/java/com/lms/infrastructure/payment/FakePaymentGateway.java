package com.lms.infrastructure.payment;

import com.lms.application.port.payment.PaymentGateway;
import com.lms.domain.payment.Order;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Cổng giả lập cho dev và demo: không gọi ra ngoài, nhưng ký và kiểm webhook như cổng thật. */
class FakePaymentGateway implements PaymentGateway {

    static final String SIGNATURE_HEADER = "x-lms-signature";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final String webUrl;
    private final SecretKeySpec key;

    FakePaymentGateway(String webUrl, String webhookSecret) {
        this.webUrl = webUrl.endsWith("/") ? webUrl.substring(0, webUrl.length() - 1) : webUrl;
        this.key = new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Override
    public String name() {
        return "fake";
    }

    @Override
    public Session createSession(Order order) {
        return new Session("fake_" + order.id(), webUrl + "/checkout/" + order.courseId() + "?orderId=" + order.id());
    }

    @Override
    public Notification parse(String body, Map<String, String> headers) {
        var given = headers == null ? null : headers.get(SIGNATURE_HEADER);
        // So sánh hằng thời gian để không lộ chữ ký đúng qua thời gian phản hồi
        if (body == null || given == null
                || !MessageDigest.isEqual(signature(body).getBytes(StandardCharsets.US_ASCII),
                given.getBytes(StandardCharsets.US_ASCII))) {
            throw new InvalidSignatureException();
        }
        try {
            JsonNode json = JSON.readTree(body);
            return new Notification(json.get("eventId").asString(), UUID.fromString(json.get("orderId").asString()),
                    json.get("success").asBoolean(), json.get("amountVnd").asLong());
        } catch (JacksonException | NullPointerException | IllegalArgumentException malformed) {
            // Chữ ký đúng mà nội dung hỏng: vẫn từ chối như sai chữ ký
            throw new InvalidSignatureException();
        }
    }

    @Override
    public SignedWebhook sign(Notification notification) {
        var json = new LinkedHashMap<String, Object>();
        json.put("eventId", notification.eventId());
        json.put("orderId", notification.orderId().toString());
        json.put("success", notification.success());
        json.put("amountVnd", notification.amountVnd());
        var body = JSON.writeValueAsString(json);
        return new SignedWebhook(body, Map.of(SIGNATURE_HEADER, signature(body)));
    }

    private String signature(String body) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
