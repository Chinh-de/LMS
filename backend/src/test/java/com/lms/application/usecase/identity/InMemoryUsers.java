package com.lms.application.usecase.identity;

import com.lms.kernel.PageResult;
import com.lms.kernel.PageQuery;
import com.lms.application.port.identity.UserRepository;
import com.lms.domain.identity.user.Email;
import com.lms.domain.identity.user.SystemRole;
import com.lms.domain.identity.user.User;
import com.lms.domain.identity.user.UserStatus;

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
