package com.lms.infrastructure.security.identity;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Component
class JwtKey {

    private final SecretKey key;

    JwtKey(@Value("${lms.security.jwt-secret:}") String secret) {
        var bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET phải dài ít nhất 32 byte");
        }
        this.key = new SecretKeySpec(bytes, "HmacSHA256");
    }

    SecretKey value() {
        return key;
    }
}
