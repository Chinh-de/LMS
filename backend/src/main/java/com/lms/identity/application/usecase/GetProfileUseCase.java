package com.lms.identity.application.usecase;

import com.lms.identity.application.query.RolePolicy;
import com.lms.identity.application.port.UserRepository;
import com.lms.shared.kernel.NotFoundException;

import java.util.UUID;

public class GetProfileUseCase implements GetProfile {

    private final UserRepository users;

    private final RolePolicy policy;

    public GetProfileUseCase(UserRepository users, RolePolicy policy) {
        this.policy = policy;
        this.users = users;
    }

    @Override
    public Result execute(UUID userId) {
        return users.findById(userId)
                .map(u -> new Result(u.id(), u.email().value(), u.displayName(),
                        AccountRole.valueOf(u.role().name()),
                        policy.permissionsOf(u.role())))
                .orElseThrow(() -> new NotFoundException("user_not_found", "Không tìm thấy người dùng"));
    }
}
