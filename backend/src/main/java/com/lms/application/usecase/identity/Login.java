package com.lms.application.usecase.identity;

import java.time.Instant;

/** Đăng nhập bằng email và mật khẩu. */
public interface Login {

    record Command(String email, String password) {}

    record Result(String value, Instant expiresAt) {}

    Result execute(Command command);
}
