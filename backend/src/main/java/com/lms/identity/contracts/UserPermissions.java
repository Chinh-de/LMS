package com.lms.identity.contracts;

import com.lms.shared.kernel.Permission;

import java.util.UUID;

/** Hỏi quyền hệ thống của một tài khoản. Tài khoản bị khóa không có quyền nào. */
public interface UserPermissions {

    boolean allows(UUID userId, Permission permission);
}
