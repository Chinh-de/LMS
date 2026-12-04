package com.lms.application.usecase.identity;

import com.lms.application.port.identity.UserRepository;
import com.lms.domain.identity.user.SystemRole;
import com.lms.domain.identity.user.UserStatus;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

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
