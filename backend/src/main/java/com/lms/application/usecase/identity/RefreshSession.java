package com.lms.application.usecase.identity;

import java.time.Instant;
import java.util.UUID;

/**
 * Cấp token mới cho phiên còn hiệu lực, để người đang làm bài hay xem video dài không bị đăng xuất giữa chừng.
 * Token cũ phải còn hợp lệ, nên đổi mật khẩu hay bị khóa vẫn chấm dứt phiên.
 */
public interface RefreshSession {

    /** {@code signedInAt}: lúc đăng nhập bằng mật khẩu, lấy từ token đang dùng. */
    Login.Result execute(UUID userId, Instant signedInAt);
}
