package com.lms.identity.application.usecase;

import com.lms.identity.application.port.PasswordHasher;
import com.lms.identity.application.port.UserRepository;
import com.lms.identity.contracts.AccountPasswordReset;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;
import com.lms.shared.kernel.Permission;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

/** Cấp mật khẩu mới cho người quên mật khẩu; hệ thống không có luồng quên mật khẩu qua email. */
public class ResetPasswordUseCase {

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
