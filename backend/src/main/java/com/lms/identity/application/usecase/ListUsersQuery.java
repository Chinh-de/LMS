package com.lms.identity.application.usecase;

import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.SystemRole;
import com.lms.identity.domain.user.UserStatus;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.util.UUID;

/** Danh sách tài khoản cho quản trị viên; không bao giờ trả mật khẩu đã băm. */
public class ListUsersQuery {

    public record Item(UUID id, String email, String displayName, SystemRole role, UserStatus status) {}

    private final UserRepository users;

    public ListUsersQuery(UserRepository users) {
        this.users = users;
    }

    public PageResult<Item> execute(String text, SystemRole role, UserStatus status, PageQuery page) {
        var found = users.findPage(text == null ? "" : text.strip(), role, status, page);
        return new PageResult<>(found.items().stream()
                .map(u -> new Item(u.id(), u.email().value(), u.displayName(), u.role(), u.status()))
                .toList(), found.page(), found.size(), found.total());
    }
}
