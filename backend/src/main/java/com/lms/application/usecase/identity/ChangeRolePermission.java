package com.lms.application.usecase.identity;

import com.lms.kernel.Permission;
import java.util.UUID;

/** Quản trị viên cấp hoặc thu một quyền của vai trò. */
public interface ChangeRolePermission {

    void execute(UUID actorId, AccountRole role, Permission permission, boolean granted);
}
