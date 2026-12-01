package com.lms.identity.application.usecase;

import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.SystemRole;
import com.lms.identity.domain.user.User;
import com.lms.identity.domain.user.UserStatus;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

import com.lms.shared.kernel.Permission;

import java.util.UUID;

public class UpdateUserUseCase {

    /** {@code status} hoặc {@code role} bằng null nghĩa là giữ nguyên. */
    public record Command(UUID actorId, UUID userId, UserStatus status, SystemRole role) {}

    private final UserRepository users;
    private final UnitOfWork unitOfWork;

    public UpdateUserUseCase(UserRepository users, UnitOfWork unitOfWork) {
        this.users = users;
        this.unitOfWork = unitOfWork;
    }

    public void execute(Command command) {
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
            if (command.status() == UserStatus.LOCKED) {
                user.lock();
            } else if (command.status() == UserStatus.ACTIVE) {
                user.unlock();
            }
            if (command.role() != null) {
                user.assignRole(command.role());
            }
            users.save(user);
            return null;
        });
    }
}
