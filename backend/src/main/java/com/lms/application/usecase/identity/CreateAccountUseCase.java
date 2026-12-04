package com.lms.application.usecase.identity;

import com.lms.application.port.identity.PasswordHasher;
import com.lms.application.port.identity.UserRepository;
import com.lms.domain.identity.user.Email;
import com.lms.domain.identity.user.SystemRole;
import com.lms.domain.identity.user.User;
import com.lms.application.shared.UnitOfWork;
import com.lms.kernel.ConflictException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.Permission;

import com.lms.application.event.identity.AccountCreatedByAdmin;
import com.lms.application.shared.EventPublisher;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class CreateAccountUseCase implements CreateAccount {

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final UnitOfWork unitOfWork;

    private final EventPublisher publisher;
    private final Clock clock;

    public CreateAccountUseCase(UserRepository users, PasswordHasher hasher, UnitOfWork unitOfWork,
                                EventPublisher publisher, Clock clock) {
        this.publisher = publisher;
        this.clock = clock;
        this.users = users;
        this.hasher = hasher;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public UUID register(Account account) {
        return unitOfWork.execute(() -> create(account, SystemRole.STUDENT));
    }

    @Override
    public UUID createByAdmin(UUID actorId, Account account, AccountRole requested) {
        var role = SystemRole.valueOf(requested.name());
        return unitOfWork.execute(() -> {
            if (users.findById(actorId).filter(u -> u.allows(Permission.USER_MANAGE)).isEmpty()) {
                throw new ForbiddenException("admin_required", "Chỉ admin được thực hiện");
            }
            var id = create(account, role);
            publisher.publish(List.of(new AccountCreatedByAdmin(UUID.randomUUID(), clock.instant(), actorId,
                    new Email(account.email()).value(), role.name())));
            return id;
        });
    }

    // Hai yêu cầu cùng email đến đồng thời thì ràng buộc unique của CSDL chặn yêu cầu sau
    private UUID create(Account account, SystemRole role) {
        var email = new Email(account.email());
        if (users.findByEmail(email).isPresent()) {
            throw new ConflictException("email_taken", "Email này đã có tài khoản");
        }
        var id = UUID.randomUUID();
        users.save(User.register(id, email, account.displayName().strip(),
                hasher.hash(account.password()), role));
        return id;
    }
}
