package com.lms.application.query.identity;

import com.lms.application.port.identity.UserRepository;
import com.lms.application.api.identity.UserDirectory;
import com.lms.application.api.identity.UserSummary;
import com.lms.application.api.identity.UserPermissions;
import com.lms.kernel.Permission;
import com.lms.domain.identity.user.Email;
import com.lms.domain.identity.user.User;
import com.lms.kernel.DomainException;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class UserDirectoryQuery implements UserDirectory, UserPermissions {

    private final UserRepository users;

    private final RolePolicy policy;

    public UserDirectoryQuery(UserRepository users, RolePolicy policy) {
        this.policy = policy;
        this.users = users;
    }

    @Override
    public Optional<UserSummary> findActiveByEmail(String email) {
        try {
            return users.findByEmail(new Email(email)).filter(User::isActive).map(UserDirectoryQuery::summary);
        } catch (DomainException malformed) {
            return Optional.empty();
        }
    }

    @Override
    public boolean allows(UUID userId, Permission permission) {
        return users.findById(userId).filter(u -> policy.allows(u, permission)).isPresent();
    }

    @Override
    public List<UserSummary> findByIds(Collection<UUID> ids) {
        return users.findAllById(ids).stream().map(UserDirectoryQuery::summary).toList();
    }

    private static UserSummary summary(User user) {
        return new UserSummary(user.id(), user.email().value(), user.displayName());
    }
}
