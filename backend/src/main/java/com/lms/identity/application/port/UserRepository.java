package com.lms.identity.application.port;

import com.lms.shared.kernel.PageResult;
import com.lms.shared.kernel.PageQuery;
import com.lms.identity.domain.user.Email;
import com.lms.identity.domain.user.User;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

    Optional<User> findById(UUID id);

    Optional<User> findByEmail(Email email);

    List<User> findAllById(Collection<UUID> ids);

    /** Sắp theo email. */
    PageResult<User> findPage(PageQuery page);

    void save(User user);
}
