package com.lms.identity.infrastructure.persistence;

import com.lms.identity.domain.user.SystemRole;
import com.lms.identity.domain.user.UserStatus;
import java.util.Locale;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.PageRequest;
import com.lms.shared.kernel.PageResult;
import com.lms.shared.kernel.PageQuery;
import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.Email;
import com.lms.identity.domain.user.User;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
class JpaUserRepository implements UserRepository {

    private final UserSpringDataRepository jpa;

    JpaUserRepository(UserSpringDataRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<User> findById(UUID id) {
        return jpa.findById(id).map(UserJpaEntity::toDomain);
    }

    @Override
    public Optional<User> findByEmail(Email email) {
        return jpa.findByEmail(email.value()).map(UserJpaEntity::toDomain);
    }

    @Override
    public List<User> findAllById(Collection<UUID> ids) {
        return jpa.findAllById(ids).stream().map(UserJpaEntity::toDomain).toList();
    }

    @Override
    public PageResult<User> findPage(String text, SystemRole role, UserStatus status, PageQuery page) {
        var found = jpa.search(text.toLowerCase(Locale.ROOT), role, status,
                PageRequest.of(page.page(), page.size(), Sort.by("email")));
        return new PageResult<>(found.stream().map(UserJpaEntity::toDomain).toList(),
                page.page(), page.size(), found.getTotalElements());
    }

    @Override
    public void save(User user) {
        jpa.save(UserJpaEntity.from(user));
    }
}
