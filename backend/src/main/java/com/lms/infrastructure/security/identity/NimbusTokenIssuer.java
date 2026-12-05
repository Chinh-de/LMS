package com.lms.infrastructure.security.identity;

import com.lms.application.port.identity.TokenIssuer;
import com.lms.domain.identity.user.User;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
class NimbusTokenIssuer implements TokenIssuer {

    private static final Duration LIFETIME = Duration.ofMinutes(30);
    /** Tên claim chứa lúc đăng nhập bằng mật khẩu (giây kể từ epoch), theo chuẩn OpenID Connect. */
    static final String SIGNED_IN_AT = "auth_time";

    private final JwtEncoder encoder;

    NimbusTokenIssuer(JwtKey key) {
        this.encoder = NimbusJwtEncoder.withSecretKey(key.value()).build();
    }

    @Override
    public IssuedToken issue(User user, Instant signedInAt) {
        var now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        var expiresAt = now.plus(LIFETIME);
        var claims = JwtClaimsSet.builder()
                .subject(user.id().toString())
                .claim("cs", user.credentialsStamp())
                .claim(SIGNED_IN_AT, signedInAt.getEpochSecond())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        var token = encoder.encode(JwtEncoderParameters.from(header, claims));
        return new IssuedToken(token.getTokenValue(), expiresAt);
    }
}
