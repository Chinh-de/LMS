package com.lms.identity.application.port;

import com.lms.identity.domain.user.Email;
import com.lms.identity.domain.user.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

    Optional<User> findById(UUID id);

    Optional<User> findByEmail(Email email);

    void save(User user);
}
