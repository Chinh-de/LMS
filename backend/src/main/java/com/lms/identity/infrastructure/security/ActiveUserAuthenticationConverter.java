package com.lms.identity.infrastructure.security;

import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.User;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Đọc trạng thái, vai trò và dấu mật khẩu từ CSDL ở mỗi request, nên khóa tài khoản hay đổi mật khẩu có hiệu lực
 * ngay.
 */
@Component
class ActiveUserAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository users;

    ActiveUserAuthenticationConverter(UserRepository users) {
        this.users = users;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        var user = users.findById(UUID.fromString(jwt.getSubject()))
                .filter(User::isActive)
                .filter(u -> u.credentialsStamp().equals(jwt.getClaimAsString("cs")))
                .orElseThrow(() -> new InvalidBearerTokenException("User is not active"));
        var authority = new SimpleGrantedAuthority("ROLE_" + user.role().name());
        return new JwtAuthenticationToken(jwt, List.of(authority));
    }
}
