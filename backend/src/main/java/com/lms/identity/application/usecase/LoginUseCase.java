package com.lms.identity.application.usecase;

import com.lms.identity.application.port.PasswordHasher;
import com.lms.identity.application.port.TokenIssuer;
import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.Email;
import com.lms.identity.domain.user.User;
import com.lms.shared.kernel.DomainException;

import java.util.Optional;

public class LoginUseCase {

    public record Command(String email, String password) {}

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final TokenIssuer tokens;
    private final String dummyHash;

    public LoginUseCase(UserRepository users, PasswordHasher hasher, TokenIssuer tokens) {
        this.users = users;
        this.hasher = hasher;
        this.tokens = tokens;
        this.dummyHash = hasher.hash("no-such-user");
    }

    public TokenIssuer.IssuedToken execute(Command command) {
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
        return tokens.issue(user.get());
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
