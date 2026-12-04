package com.lms.application.query.identity;

import com.lms.application.usecase.identity.AccountRole;
import com.lms.kernel.Permission;
import java.util.List;
import java.util.Set;

/** Bảng vai trò và quyền cho trang quản trị. */
public interface ViewRoleOverview {

    record Result(AccountRole role, long users, Set<Permission> permissions, List<Permission> fixed) {}

    List<Result> execute();
}
