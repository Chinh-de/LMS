package com.lms.application.usecase.identity;

import com.lms.application.port.identity.PasswordHasher;
import com.lms.application.port.identity.UserRepository;
import com.lms.application.event.identity.AccountPasswordReset;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;
import com.lms.kernel.Permission;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class ResetPasswordUseCase implements ResetPassword {

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public ResetPasswordUseCase(UserRepository users, PasswordHasher hasher, UnitOfWork unitOfWork,
                                EventPublisher publisher, Clock clock) {
        this.users = users;
        this.hasher = hasher;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Override
    public void execute(UUID actorId, UUID userId, String newPassword) {
        unitOfWork.execute(() -> {
            if (users.findById(actorId).filter(u -> u.allows(Permission.USER_MANAGE)).isEmpty()) {
                throw new ForbiddenException("admin_required", "Chỉ admin được thực hiện");
            }
            if (actorId.equals(userId)) {
                throw new DomainException("cannot_change_self", "Hãy đổi mật khẩu của mình ở trang tài khoản");
            }
            var user = users.findById(userId)
                    .orElseThrow(() -> new NotFoundException("user_not_found", "Không tìm thấy người dùng"));
            user.changePasswordHash(hasher.hash(newPassword));
            users.save(user);
            publisher.publish(List.of(new AccountPasswordReset(UUID.randomUUID(), clock.instant(), actorId,
                    user.email().value())));
            return null;
        });
    }
}
