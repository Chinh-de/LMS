package com.lms.identity.application.usecase;

import com.lms.identity.domain.user.SystemRole;
import com.lms.identity.domain.user.UserStatus;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/** Enum khai báo lại cho presentation phải khớp domain, kể cả thứ tự, vì JSON dựa vào đó. */
class AccountEnumsTest {

    @Test
    void roleNamesMatchDomain() {
        assertThat(names(AccountRole.values())).isEqualTo(names(SystemRole.values()));
    }

    @Test
    void statusNamesMatchDomain() {
        assertThat(names(AccountStatus.values())).isEqualTo(names(UserStatus.values()));
    }

    private static java.util.List<String> names(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).toList();
    }
}
