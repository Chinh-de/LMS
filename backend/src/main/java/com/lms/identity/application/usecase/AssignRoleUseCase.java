package com.lms.identity.application.usecase;

import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.SystemRole;
import com.lms.shared.application.UnitOfWork;

import java.util.UUID;

public class AssignRoleUseCase {

    public record Command(UUID actorId, UUID userId, SystemRole role) {}

    private final UserRepository users;
    private final UnitOfWork unitOfWork;

    public AssignRoleUseCase(UserRepository users, UnitOfWork unitOfWork) {
        this.users = users;
        this.unitOfWork = unitOfWork;
    }

    public void execute(Command command) {
        unitOfWork.execute(() -> {
            var user = AdminUserChange.loadTarget(users, command.actorId(), command.userId());
            user.assignRole(command.role());
            users.save(user);
            return null;
        });
    }
}
