package com.lms.identity.application.query;

import com.lms.identity.application.port.RolePermissionStore;
import com.lms.identity.domain.user.SystemRole;
import com.lms.identity.domain.user.User;
import com.lms.shared.kernel.Permission;

import java.util.EnumSet;
import java.util.Set;

/** Quyền thực tế của một vai trò: mặc định trong mã, cộng chỉnh sửa của quản trị viên. */
public class RolePolicy {

    private final RolePermissionStore store;

    public RolePolicy(RolePermissionStore store) {
        this.store = store;
    }

    /** Quyền quản lý người dùng không chỉnh được: admin luôn có, vai trò khác không bao giờ có. */
    public static boolean fixed(Permission permission) {
        return permission == Permission.USER_MANAGE;
    }

    public Set<Permission> permissionsOf(SystemRole role) {
        var result = EnumSet.noneOf(Permission.class);
        result.addAll(role.permissions());
        store.overrides(role).forEach((permission, granted) -> {
            if (fixed(permission)) {
                return;
            }
            if (granted) {
                result.add(permission);
            } else {
                result.remove(permission);
            }
        });
        return result;
    }

    public boolean allows(User user, Permission permission) {
        return user.isActive() && permissionsOf(user.role()).contains(permission);
    }
}
