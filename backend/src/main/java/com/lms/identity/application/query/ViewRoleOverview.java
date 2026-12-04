package com.lms.identity.application.query;

import com.lms.identity.application.usecase.AccountRole;
import com.lms.shared.kernel.Permission;
import java.util.List;
import java.util.Set;

/** Bảng vai trò và quyền cho trang quản trị. */
public interface ViewRoleOverview {

    record Result(AccountRole role, long users, Set<Permission> permissions, List<Permission> fixed) {}

    List<Result> execute();
}
