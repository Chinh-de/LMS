package com.lms.identity.application.usecase;

import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.SystemRole;
import com.lms.identity.domain.user.UserStatus;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

public class ListUsersQuery implements ListUsers {

    private final UserRepository users;

    public ListUsersQuery(UserRepository users) {
        this.users = users;
    }

    @Override
    public PageResult<Result> execute(String text, AccountRole role, AccountStatus status, PageQuery page) {
        var found = users.findPage(text == null ? "" : text.strip(),
                role == null ? null : SystemRole.valueOf(role.name()),
                status == null ? null : UserStatus.valueOf(status.name()), page);
        return new PageResult<>(found.items().stream()
                .map(u -> new Result(u.id(), u.email().value(), u.displayName(),
                        AccountRole.valueOf(u.role().name()), AccountStatus.valueOf(u.status().name())))
                .toList(), found.page(), found.size(), found.total());
    }
}
