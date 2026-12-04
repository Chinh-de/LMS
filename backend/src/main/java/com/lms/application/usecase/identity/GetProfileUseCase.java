package com.lms.application.usecase.identity;

import com.lms.application.query.identity.RolePolicy;
import com.lms.application.port.identity.UserRepository;
import com.lms.kernel.NotFoundException;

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
