package com.lms.identity.application.usecase;

import com.lms.identity.application.port.LoginAttempts;
import com.lms.identity.application.port.PasswordHasher;
import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.User;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.NotFoundException;
import com.lms.shared.kernel.TooManyRequestsException;

import java.util.UUID;
import java.util.function.Consumer;

/** Việc mỗi người tự làm trên tài khoản của mình. */
public class ProfileUseCases {

    private static final int MAX_ATTEMPTS = 5;

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final LoginAttempts attempts;
    private final UnitOfWork unitOfWork;

    public ProfileUseCases(UserRepository users, PasswordHasher hasher, LoginAttempts attempts,
                           UnitOfWork unitOfWork) {
        this.users = users;
        this.hasher = hasher;
        this.attempts = attempts;
        this.unitOfWork = unitOfWork;
    }

    public void rename(UUID userId, String displayName) {
        change(userId, user -> user.rename(displayName.strip()));
    }

    public void changePassword(UUID userId, String currentPassword, String newPassword) {
        // Người cầm được token cũng không được dò mật khẩu hiện tại không giới hạn
        var key = "password:" + userId;
        if (attempts.register(key) > MAX_ATTEMPTS) {
            throw new TooManyRequestsException("too_many_attempts", "Bạn thử quá nhiều lần, hãy thử lại sau");
        }
        change(userId, user -> {
            if (!hasher.matches(currentPassword, user.passwordHash())) {
                throw new DomainException("wrong_password", "Mật khẩu hiện tại không đúng");
            }
            user.changePasswordHash(hasher.hash(newPassword));
        });
        attempts.reset(key);
    }

    private void change(UUID userId, Consumer<User> modification) {
        unitOfWork.execute(() -> {
            var user = users.findById(userId)
                    .orElseThrow(() -> new NotFoundException("user_not_found", "Không tìm thấy người dùng"));
            modification.accept(user);
            users.save(user);
            return null;
        });
    }
}
