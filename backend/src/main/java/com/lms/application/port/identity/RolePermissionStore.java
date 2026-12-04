package com.lms.application.port.identity;

import com.lms.domain.identity.user.SystemRole;
import com.lms.kernel.Permission;

import java.util.Map;

public interface RolePermissionStore {

    /** Những quyền của vai trò đã được chỉnh khác mặc định. */
    Map<Permission, Boolean> overrides(SystemRole role);

    void set(SystemRole role, Permission permission, boolean granted);
}
