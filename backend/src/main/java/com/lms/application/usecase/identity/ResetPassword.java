package com.lms.application.usecase.identity;

import java.util.UUID;

/** Cấp mật khẩu mới cho người quên mật khẩu; hệ thống không có luồng quên mật khẩu qua email. */
public interface ResetPassword {

    void execute(UUID actorId, UUID userId, String newPassword);
}
