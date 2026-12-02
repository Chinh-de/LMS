package com.lms.identity.application.query;

import com.lms.identity.application.port.UserRepository;
import com.lms.identity.contracts.UserDirectory;
import com.lms.identity.contracts.UserSummary;
import com.lms.identity.contracts.UserPermissions;
import com.lms.shared.kernel.Permission;
import com.lms.identity.domain.user.Email;
import com.lms.identity.domain.user.User;
import com.lms.shared.kernel.DomainException;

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
