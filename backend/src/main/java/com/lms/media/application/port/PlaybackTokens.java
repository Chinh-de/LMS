package com.lms.media.application.port;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Token nằm trong đường dẫn playlist, để trình phát video không cần gửi header đăng nhập. */
public interface PlaybackTokens {

    record Grant(UUID assetId, Instant expiresAt) {}

    String issue(UUID assetId, Instant expiresAt);

    /** Rỗng nếu token sai định dạng hoặc bị sửa. Hạn dùng do bên gọi kiểm tra. */
    Optional<Grant> verify(String token);
}
