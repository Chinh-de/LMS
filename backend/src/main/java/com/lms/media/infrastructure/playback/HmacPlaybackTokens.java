package com.lms.media.infrastructure.playback;

import com.lms.media.application.port.PlaybackTokens;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

/** Token dạng {@code assetId.hạn.chữ-ký}, ký bằng HMAC-SHA256. */
class HmacPlaybackTokens implements PlaybackTokens {

    // Tách miền: chữ ký ở đây không dùng được cho mục đích khác dù chung khóa
    private static final String DOMAIN = "lms-playback:";

    private final SecretKeySpec key;

    HmacPlaybackTokens(String secret) {
        var bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("Khóa ký link xem phải dài ít nhất 32 byte");
        }
        this.key = new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Override
    public String issue(UUID assetId, Instant expiresAt) {
        var payload = assetId + "." + expiresAt.getEpochSecond();
        return payload + "." + signature(payload);
    }

    @Override
    public Optional<Grant> verify(String token) {
        int split = token.lastIndexOf('.');
        if (split < 0) {
            return Optional.empty();
        }
        var payload = token.substring(0, split);
        // So sánh thời gian cố định để không lộ chữ ký qua thời gian phản hồi
        if (!MessageDigest.isEqual(signature(payload).getBytes(StandardCharsets.US_ASCII),
                token.substring(split + 1).getBytes(StandardCharsets.US_ASCII))) {
            return Optional.empty();
        }
        var parts = payload.split("\\.");
        return Optional.of(new Grant(UUID.fromString(parts[0]), Instant.ofEpochSecond(Long.parseLong(parts[1]))));
    }

    private String signature(String payload) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal((DOMAIN + payload).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
