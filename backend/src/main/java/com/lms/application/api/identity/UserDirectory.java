package com.lms.application.api.identity;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Tra cứu người dùng cho module khác, không lộ mật khẩu hay trạng thái nội bộ. */
public interface UserDirectory {

    /** Chỉ trả tài khoản đang hoạt động. */
    Optional<UserSummary> findActiveByEmail(String email);

    List<UserSummary> findByIds(Collection<UUID> ids);
}
