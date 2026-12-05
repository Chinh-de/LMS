package com.lms.application.usecase.identity;

import com.lms.application.port.identity.TokenIssuer;
import com.lms.domain.identity.user.Email;
import com.lms.domain.identity.user.SystemRole;
import com.lms.domain.identity.user.User;
import com.lms.kernel.DomainException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RefreshSessionTest {

    private static final Instant NOW = Instant.parse("2026-12-06T12:00:00Z");

    private final InMemoryUsers users = new InMemoryUsers();
    /** Token giả ghi lại thời điểm đăng nhập ban đầu để kiểm tra nó được giữ qua các lần gia hạn. */
    private final TokenIssuer tokens = (user, signedInAt) -> new TokenIssuer.IssuedToken("since-" + signedInAt, NOW);
    private final RefreshSessionUseCase refresh =
            new RefreshSessionUseCase(users, tokens, Clock.fixed(NOW, ZoneOffset.UTC));
    private final User user = User.register(UUID.randomUUID(), new Email("an@lms.test"), "An", "hash",
            SystemRole.STUDENT);

    @Test
    void renewingKeepsTheOriginalSignInTime() {
        users.save(user);
        var signedIn = NOW.minus(Duration.ofHours(2));

        assertThat(refresh.execute(user.id(), signedIn).value()).isEqualTo("since-" + signedIn);
    }

    @Test
    void aSessionOlderThanEightHoursMustSignInAgain() {
        users.save(user);

        assertThatThrownBy(() -> refresh.execute(user.id(), NOW.minus(Duration.ofHours(8)).minusSeconds(1)))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.code()).isEqualTo("session_too_old"));
    }
}
