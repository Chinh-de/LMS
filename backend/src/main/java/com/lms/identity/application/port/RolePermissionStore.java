package com.lms.identity.application.port;

import com.lms.identity.domain.user.SystemRole;
import com.lms.shared.kernel.Permission;

import java.util.Map;

public interface RolePermissionStore {

    /** Những quyền của vai trò đã được chỉnh khác mặc định. */
    Map<Permission, Boolean> overrides(SystemRole role);

    void set(SystemRole role, Permission permission, boolean granted);
}
