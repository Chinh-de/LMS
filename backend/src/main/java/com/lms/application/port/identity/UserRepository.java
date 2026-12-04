package com.lms.application.port.identity;

import com.lms.domain.identity.user.SystemRole;
import com.lms.domain.identity.user.UserStatus;
import com.lms.kernel.PageResult;
import com.lms.kernel.PageQuery;
import com.lms.domain.identity.user.Email;
import com.lms.domain.identity.user.User;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

    Optional<User> findById(UUID id);

    Optional<User> findByEmail(Email email);

    List<User> findAllById(Collection<UUID> ids);

    /** Sắp theo email. {@code text} rỗng, {@code role} hay {@code status} null nghĩa là không lọc theo đó. */
    PageResult<User> findPage(String text, SystemRole role, UserStatus status, PageQuery page);

    void save(User user);
}
