package com.lms.identity.application.usecase;

import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.User;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;

import java.util.UUID;

/** Quy tắc chung khi admin thay đổi người dùng khác. */
final class AdminUserChange {

    private AdminUserChange() {
    }

    static User loadTarget(UserRepository users, UUID actorId, UUID targetId) {
        if (users.findById(actorId).filter(User::isAdmin).isEmpty()) {
            throw new ForbiddenException("admin_required", "Chỉ admin được thực hiện");
        }
        // Ngăn admin tự khóa hoặc tự hạ quyền rồi không còn ai quản trị
        if (actorId.equals(targetId)) {
            throw new DomainException("cannot_change_self", "Không thể tự thay đổi tài khoản của mình");
        }
        return users.findById(targetId)
                .orElseThrow(() -> new NotFoundException("user_not_found", "Không tìm thấy người dùng"));
    }
}
