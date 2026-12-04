package com.lms.identity.application.usecase;

import com.lms.shared.kernel.Permission;
import java.util.UUID;

/** Quản trị viên cấp hoặc thu một quyền của vai trò. */
public interface ChangeRolePermission {

    void execute(UUID actorId, AccountRole role, Permission permission, boolean granted);
}
