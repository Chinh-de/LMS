package com.lms.identity.domain.user;

import com.lms.shared.kernel.Permission;

import java.util.Set;

/** RBAC: mỗi tài khoản một vai trò, mỗi vai trò một tập quyền cố định. */
public enum SystemRole {
    ADMIN(Permission.USER_MANAGE, Permission.CATEGORY_MANAGE, Permission.PROMOTION_MANAGE,
            Permission.REVIEW_MODERATE),
    INSTRUCTOR(Permission.COURSE_CREATE),
    STUDENT(Permission.COURSE_ENROLL);

    private final Set<Permission> permissions;

    SystemRole(Permission... granted) {
        this.permissions = Set.of(granted);
    }

    public Set<Permission> permissions() {
        return permissions;
    }
}
