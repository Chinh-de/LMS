package com.lms.identity.application.usecase;

import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.UserStatus;
import com.lms.shared.application.UnitOfWork;

import java.util.UUID;

public class ChangeUserStatusUseCase {

    public record Command(UUID actorId, UUID userId, UserStatus status) {}

    private final UserRepository users;
    private final UnitOfWork unitOfWork;

    public ChangeUserStatusUseCase(UserRepository users, UnitOfWork unitOfWork) {
        this.users = users;
        this.unitOfWork = unitOfWork;
    }

    public void execute(Command command) {
        unitOfWork.execute(() -> {
            var user = AdminUserChange.loadTarget(users, command.actorId(), command.userId());
            if (command.status() == UserStatus.LOCKED) {
                user.lock();
            } else {
                user.unlock();
            }
            users.save(user);
            return null;
        });
    }
}
