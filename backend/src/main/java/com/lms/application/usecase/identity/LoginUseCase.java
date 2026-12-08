package com.lms.application.usecase.identity;

import com.lms.application.port.identity.LoginAttempts;
import com.lms.application.port.identity.PasswordHasher;
import com.lms.application.port.identity.TokenIssuer;
import com.lms.application.port.identity.UserRepository;
import com.lms.domain.identity.user.Email;
import com.lms.domain.identity.user.User;
import com.lms.kernel.DomainException;
import com.lms.kernel.TooManyRequestsException;

import java.time.Clock;
import java.util.Locale;
import java.util.Optional;

public class LoginUseCase implements Login {

    private static final int MAX_ATTEMPTS = 5;

    private final UserRepository users;
    private final LoginAttempts attempts;
    private final PasswordHasher hasher;
    private final TokenIssuer tokens;
    private final String dummyHash;

    private final Clock clock;

    public LoginUseCase(UserRepository users, PasswordHasher hasher, TokenIssuer tokens,
                        LoginAttempts attempts, Clock clock) {
        this.clock = clock;
        this.users = users;
        this.attempts = attempts;
        this.hasher = hasher;
        this.tokens = tokens;
        this.dummyHash = hasher.hash("no-such-user");
    }

    @Override
    public Result execute(Command command) {
        var key = command.email().strip().toLowerCase(Locale.ROOT);
        // Kiểm tra trước khi băm mật khẩu, nên request bị chặn không tốn CPU
        if (attempts.register(key) > MAX_ATTEMPTS) {
            throw new TooManyRequestsException("too_many_attempts",
                    "Đăng nhập sai quá nhiều lần, hãy thử lại sau");
        }
        var user = find(command.email());
        // Luôn băm một lần, để thời gian phản hồi không tiết lộ email có tồn tại hay không
        var hash = user.map(User::passwordHash).orElse(dummyHash);
        boolean passwordMatches = hasher.matches(command.password(), hash);
        if (user.isEmpty() || !passwordMatches) {
            throw invalidCredentials();
        }
        if (!user.get().isActive()) {
            throw new DomainException("user_locked", "Tài khoản đã bị khóa");
        }
        attempts.reset(key);
        var token = tokens.issue(user.get(), clock.instant());
        return new Result(token.value(), token.expiresAt());
    }

    private Optional<User> find(String rawEmail) {
        try {
            return users.findByEmail(new Email(rawEmail));
        } catch (DomainException malformed) {
            return Optional.empty();
        }
    }

    private static DomainException invalidCredentials() {
        return new DomainException("invalid_credentials", "Email hoặc mật khẩu không đúng");
    }
}
