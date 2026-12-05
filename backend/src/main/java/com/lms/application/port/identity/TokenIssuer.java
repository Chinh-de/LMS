package com.lms.application.port.identity;

import com.lms.domain.identity.user.User;

import java.time.Instant;

public interface TokenIssuer {

    record IssuedToken(String value, Instant expiresAt) {}

    /** {@code signedInAt}: lúc đăng nhập bằng mật khẩu, giữ nguyên qua các lần gia hạn để giới hạn tuổi phiên. */
    IssuedToken issue(User user, Instant signedInAt);
}
