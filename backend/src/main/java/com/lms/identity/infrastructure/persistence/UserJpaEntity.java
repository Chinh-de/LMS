package com.lms.identity.infrastructure.persistence;

import com.lms.identity.domain.user.Email;
import com.lms.identity.domain.user.SystemRole;
import com.lms.identity.domain.user.User;
import com.lms.identity.domain.user.UserStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "users", schema = "identity")
class UserJpaEntity {

    @Id
    private UUID id;
    private String email;
    @Column(name = "display_name")
    private String displayName;
    @Column(name = "password_hash")
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    private SystemRole role;
    @Enumerated(EnumType.STRING)
    private UserStatus status;

    protected UserJpaEntity() {
    }

    static UserJpaEntity from(User user) {
        var entity = new UserJpaEntity();
        entity.id = user.id();
        entity.email = user.email().value();
        entity.displayName = user.displayName();
        entity.passwordHash = user.passwordHash();
        entity.role = user.role();
        entity.status = user.status();
        return entity;
    }

    User toDomain() {
        return User.restore(id, new Email(email), displayName, passwordHash, role, status);
    }
}
