package com.lms.identity.application.usecase;

import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.Email;
import com.lms.identity.domain.user.User;

import java.util.HashMap;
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

    public void save(User user) {
        byId.put(user.id(), user);
    }
}
