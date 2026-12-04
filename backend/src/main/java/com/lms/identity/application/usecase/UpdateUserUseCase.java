package com.lms.identity.application.usecase;

import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.SystemRole;
import com.lms.identity.domain.user.User;
import com.lms.identity.domain.user.UserStatus;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.kernel.IntegrationEvent;
import com.lms.identity.contracts.AccountLockChanged;
import com.lms.identity.contracts.AccountRoleChanged;

import java.time.Clock;
import java.util.ArrayList;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

import com.lms.shared.kernel.Permission;

import java.util.UUID;

public class UpdateUserUseCase implements UpdateUser {

    private final UserRepository users;
    private final UnitOfWork unitOfWork;

    private final EventPublisher publisher;
    private final Clock clock;

    public UpdateUserUseCase(UserRepository users, UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        this.publisher = publisher;
        this.clock = clock;
        this.users = users;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void execute(Command command) {
        var status = command.status() == null ? null : UserStatus.valueOf(command.status().name());
        var role = command.role() == null ? null : SystemRole.valueOf(command.role().name());
        unitOfWork.execute(() -> {
            if (users.findById(command.actorId()).filter(u -> u.allows(Permission.USER_MANAGE)).isEmpty()) {
                throw new ForbiddenException("admin_required", "Chỉ admin được thực hiện");
            }
            // Ngăn admin tự khóa hoặc tự hạ quyền rồi không còn ai quản trị
            if (command.actorId().equals(command.userId())) {
                throw new DomainException("cannot_change_self", "Không thể tự thay đổi tài khoản của mình");
            }
            var user = users.findById(command.userId())
                    .orElseThrow(() -> new NotFoundException("user_not_found", "Không tìm thấy người dùng"));
            var events = new ArrayList<IntegrationEvent>();
            var email = user.email().value();
            if (status != null && status != user.status()) {
                boolean locked = status == UserStatus.LOCKED;
                if (locked) {
                    user.lock();
                } else {
                    user.unlock();
                }
                events.add(new AccountLockChanged(UUID.randomUUID(), clock.instant(), command.actorId(),
                        email, locked));
            }
            if (role != null && role != user.role()) {
                events.add(new AccountRoleChanged(UUID.randomUUID(), clock.instant(), command.actorId(),
                        email, user.role().name(), role.name()));
                user.assignRole(role);
            }
            users.save(user);
            publisher.publish(events);
            return null;
        });
    }
}
