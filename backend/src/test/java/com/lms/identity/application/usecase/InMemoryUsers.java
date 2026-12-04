package com.lms.identity.application.usecase;

import com.lms.shared.kernel.PageResult;
import com.lms.shared.kernel.PageQuery;
import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.Email;
import com.lms.identity.domain.user.SystemRole;
import com.lms.identity.domain.user.User;
import com.lms.identity.domain.user.UserStatus;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

class InMemoryUsers implements UserRepository {

    private final Map<UUID, User> byId = new HashMap<>();

    public Optional<User> findById(UUID id) {
        return Optional.ofNullable(byId.get(id));
    }

    public Optional<User> findByEmail(Email email) {
        return byId.values().stream().filter(user -> user.email().equals(email)).findFirst();
    }

    public List<User> findAllById(Collection<UUID> ids) {
        return ids.stream().map(byId::get).filter(Objects::nonNull).toList();
    }

    public void save(User user) {
        byId.put(user.id(), user);
    }

    @Override
    public PageResult<User> findPage(String text, SystemRole role, UserStatus status, PageQuery page) {
        throw new UnsupportedOperationException();
    }
}
