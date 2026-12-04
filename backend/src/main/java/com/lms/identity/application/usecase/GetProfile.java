package com.lms.identity.application.usecase;

import com.lms.shared.kernel.Permission;
import java.util.Set;
import java.util.UUID;

/** Xem hồ sơ và quyền thực tế của một tài khoản. */
public interface GetProfile {

    record Result(UUID id, String email, String displayName, AccountRole role,
                  Set<Permission> permissions) {}

    Result execute(UUID userId);
}
