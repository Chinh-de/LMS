package com.lms.identity.infrastructure.security;

import com.lms.identity.contracts.CurrentUser;
import com.lms.identity.contracts.CurrentUserProvider;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
class SecurityContextCurrentUserProvider implements CurrentUserProvider {

    @Override
    public CurrentUser require() {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token) {
            boolean admin = token.getAuthorities().stream()
                    .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
            return new CurrentUser(UUID.fromString(token.getName()), admin);
        }
        throw new IllegalStateException("No authenticated user");
    }
}
