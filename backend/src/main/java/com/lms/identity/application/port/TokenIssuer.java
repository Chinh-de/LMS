package com.lms.identity.application.port;

import com.lms.identity.domain.user.User;

import java.time.Instant;

public interface TokenIssuer {

    record IssuedToken(String value, Instant expiresAt) {}

    IssuedToken issue(User user);
}
