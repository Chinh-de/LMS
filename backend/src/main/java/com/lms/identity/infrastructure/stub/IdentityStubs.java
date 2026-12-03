package com.lms.identity.infrastructure.stub;

import com.lms.identity.contracts.CurrentUser;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.identity.contracts.UserDirectory;
import com.lms.identity.contracts.UserPermissions;
import com.lms.identity.contracts.UserStatistics;
import com.lms.identity.contracts.UserSummary;
import com.lms.shared.kernel.ForbiddenException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * STUB tạm thời cho contract của identity trong tuần làm lại. Mỗi bean thay bằng bản thật thì xóa @Bean tương ứng.
 * Không đăng nhập: người dùng hiện tại lấy từ header {@code X-User-Id}; mọi quyền đều cho phép.
 * Thay bởi issue #4 (đăng nhập, bộ lọc JWT) và #5 (bản thật của các contract).
 */
@Configuration(proxyBeanMethods = false)
class IdentityStubs {

    private static final Logger log = LoggerFactory.getLogger(IdentityStubs.class);

    @Bean
    @ConditionalOnWebApplication
    SecurityFilterChain stubSecurity(HttpSecurity http) throws Exception {
        log.warn("identity đang chạy STUB: không xác thực, mọi request đều được phép");
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .build();
    }

    @Bean
    CurrentUserProvider stubCurrentUserProvider() {
        return () -> {
            var attributes = RequestContextHolder.getRequestAttributes();
            String header = attributes instanceof ServletRequestAttributes servlet
                    ? servlet.getRequest().getHeader("X-User-Id") : null;
            if (header == null || header.isBlank()) {
                throw new ForbiddenException("stub_no_user",
                        "Stub identity: gửi header X-User-Id (UUID) để giả làm một người dùng");
            }
            return new CurrentUser(UUID.fromString(header.trim()));
        };
    }

    @Bean
    UserDirectory stubUserDirectory() {
        return new UserDirectory() {
            @Override
            public Optional<UserSummary> findActiveByEmail(String email) {
                return Optional.empty();
            }

            @Override
            public List<UserSummary> findByIds(Collection<UUID> ids) {
                return List.of();
            }
        };
    }

    @Bean
    UserPermissions stubUserPermissions() {
        return (userId, permission) -> true;
    }

    @Bean
    UserStatistics stubUserStatistics() {
        return () -> new UserStatistics.Counts(Map.of(), 0);
    }
}
