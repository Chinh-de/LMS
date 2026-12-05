package com.lms.application.usecase.identity;

import com.lms.application.port.identity.TokenIssuer;
import com.lms.application.port.identity.UserRepository;
import com.lms.kernel.DomainException;
import com.lms.kernel.NotFoundException;

import java.util.UUID;

public class RefreshSessionUseCase implements RefreshSession {

    private final UserRepository users;
    private final TokenIssuer tokens;

    public RefreshSessionUseCase(UserRepository users, TokenIssuer tokens) {
        this.users = users;
        this.tokens = tokens;
    }

    @Override
    public Login.Result execute(UUID userId) {
        var user = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("user_not_found", "Không tìm thấy người dùng"));
        // Token còn hạn của tài khoản vừa bị khóa không được dùng để kéo dài phiên
        if (!user.isActive()) {
            throw new DomainException("user_locked", "Tài khoản đã bị khóa");
        }
        var token = tokens.issue(user);
        return new Login.Result(token.value(), token.expiresAt());
    }
}
