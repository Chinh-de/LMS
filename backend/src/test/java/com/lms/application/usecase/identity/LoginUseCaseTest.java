package com.lms.application.usecase.identity;

import com.lms.application.port.identity.LoginAttempts;
import com.lms.application.port.identity.PasswordHasher;
import com.lms.application.port.identity.TokenIssuer;
import com.lms.domain.identity.user.Email;
import com.lms.domain.identity.user.SystemRole;
import com.lms.domain.identity.user.User;
import com.lms.kernel.DomainException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginUseCaseTest {

    private final InMemoryUsers users = new InMemoryUsers();
    private final PasswordHasher hasher = new PasswordHasher() {
        public String hash(String raw) {
            return "hashed:" + raw;
        }

        public boolean matches(String raw, String hash) {
            return hash.equals(hash(raw));
        }
    };
    private final TokenIssuer tokens =
            (user, signedInAt) -> new TokenIssuer.IssuedToken("token-for-" + user.id(), Instant.EPOCH);
    private final LoginAttempts attempts = new LoginAttempts() {
        public long register(String key) {
            return 1;
        }

        public void reset(String key) {
        }
    };
    private final LoginUseCase login = new LoginUseCase(users, hasher, tokens, attempts, java.time.Clock.systemUTC());

    private User existing() {
        var user = User.register(
                UUID.randomUUID(), new Email("an@lms.test"), "An", "hashed:secret", SystemRole.STUDENT);
        users.save(user);
        return user;
    }

    @Test
    void returnsTokenForValidCredentialsIgnoringEmailCase() {
        var user = existing();

        var result = login.execute(new LoginUseCase.Command(" AN@lms.test ", "secret"));

        assertThat(result.value()).isEqualTo("token-for-" + user.id());
    }

    @ParameterizedTest
    @CsvSource({"nobody@lms.test, secret", "an@lms.test, wrong", "not-an-email, secret"})
    void badCredentialsGiveTheSameError(String email, String password) {
        existing();

        assertThatThrownBy(() -> login.execute(new LoginUseCase.Command(email, password)))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo("invalid_credentials"));
    }

    @Test
    void lockedUserCannotLogin() {
        existing().lock();

        assertThatThrownBy(() -> login.execute(new LoginUseCase.Command("an@lms.test", "secret")))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo("user_locked"));
    }
}
