package com.lms.identity.application.usecase;

import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import java.util.UUID;

/** Danh sách tài khoản cho quản trị viên; không bao giờ trả mật khẩu đã băm. */
public interface ListUsers {

    record Result(UUID id, String email, String displayName, AccountRole role, AccountStatus status) {}

    /** {@code text}, {@code role}, {@code status} bằng null nghĩa là không lọc theo đó. */
    PageResult<Result> execute(String text, AccountRole role, AccountStatus status, PageQuery page);
}
