package com.lms.application.usecase.identity;

import java.util.UUID;

/** Quản trị viên khóa, mở khóa hoặc đổi vai trò một tài khoản. */
public interface UpdateUser {

    /** {@code status} hoặc {@code role} bằng null nghĩa là giữ nguyên. */
    record Command(UUID actorId, UUID userId, AccountStatus status, AccountRole role) {}

    void execute(Command command);
}
