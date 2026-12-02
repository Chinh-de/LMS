package com.lms.identity.application.usecase;

import com.lms.identity.application.query.RolePolicy;
import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.SystemRole;
import com.lms.shared.kernel.NotFoundException;

import com.lms.shared.kernel.Permission;

import java.util.Set;
import java.util.UUID;

public class GetProfileUseCase {

    public record Profile(UUID id, String email, String displayName, SystemRole role,
                          Set<Permission> permissions) {}

    private final UserRepository users;

    private final RolePolicy policy;

    public GetProfileUseCase(UserRepository users, RolePolicy policy) {
        this.policy = policy;
        this.users = users;
    }

    public Profile execute(UUID userId) {
        return users.findById(userId)
                .map(u -> new Profile(u.id(), u.email().value(), u.displayName(), u.role(),
                        policy.permissionsOf(u.role())))
                .orElseThrow(() -> new NotFoundException("user_not_found", "Không tìm thấy người dùng"));
    }
}
