package com.lms.infrastructure.security.identity;

import com.lms.application.api.identity.CurrentUser;
import com.lms.application.api.identity.CurrentUserProvider;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
class SecurityContextCurrentUserProvider implements CurrentUserProvider {

    @Override
    public CurrentUser require() {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token) {
            return new CurrentUser(UUID.fromString(token.getName()));
        }
        throw new IllegalStateException("No authenticated user");
    }
}
