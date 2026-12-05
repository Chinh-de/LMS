package com.lms.application.usecase.identity;

import com.lms.application.port.identity.TokenIssuer;
import com.lms.application.port.identity.UserRepository;
import com.lms.kernel.DomainException;
import com.lms.kernel.NotFoundException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public class RefreshSessionUseCase implements RefreshSession {

    private final UserRepository users;
    /** Trang bỏ mở trên máy dùng chung cũng phải đăng nhập lại sau một ngày học. */
    private static final Duration MAX_SESSION = Duration.ofHours(8);

    private final TokenIssuer tokens;
    private final Clock clock;

    public RefreshSessionUseCase(UserRepository users, TokenIssuer tokens, Clock clock) {
        this.users = users;
        this.tokens = tokens;
        this.clock = clock;
    }

    @Override
    public Login.Result execute(UUID userId, Instant signedInAt) {
        if (signedInAt.plus(MAX_SESSION).isBefore(clock.instant())) {
            throw new DomainException("session_too_old", "Phiên đăng nhập đã quá 8 giờ, hãy đăng nhập lại");
        }
        var user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("user_not_found", "Không tìm thấy người dùng"));
        // Token còn hạn của tài khoản vừa bị khóa không được dùng để kéo dài phiên
        if (!user.isActive()) {
            throw new DomainException("user_locked", "Tài khoản đã bị khóa");
        }
        var token = tokens.issue(user, signedInAt);
        return new Login.Result(token.value(), token.expiresAt());
    }
}
