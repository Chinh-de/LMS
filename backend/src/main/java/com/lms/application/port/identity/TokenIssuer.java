package com.lms.application.port.identity;

import com.lms.domain.identity.user.User;

import java.time.Instant;

public interface TokenIssuer {

    record IssuedToken(String value, Instant expiresAt) {}

    IssuedToken issue(User user);
}
