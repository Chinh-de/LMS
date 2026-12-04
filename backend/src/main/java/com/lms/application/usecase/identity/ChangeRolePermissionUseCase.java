package com.lms.application.usecase.identity;

import com.lms.application.port.identity.RolePermissionStore;
import com.lms.application.port.identity.UserRepository;
import com.lms.application.query.identity.RolePolicy;
import com.lms.application.event.identity.RolePermissionChanged;
import com.lms.domain.identity.user.SystemRole;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.Permission;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class ChangeRolePermissionUseCase implements ChangeRolePermission {

    private final UserRepository users;
    private final RolePermissionStore store;
    private final RolePolicy policy;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public ChangeRolePermissionUseCase(UserRepository users, RolePermissionStore store, RolePolicy policy,
                                       UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        this.users = users;
        this.store = store;
        this.policy = policy;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Override
    public void execute(UUID actorId, AccountRole requested, Permission permission, boolean granted) {
        var role = SystemRole.valueOf(requested.name());
        unitOfWork.execute(() -> {
            if (users.findById(actorId).filter(u -> u.allows(Permission.USER_MANAGE)).isEmpty()) {
                throw new ForbiddenException("admin_required", "Chỉ admin được thực hiện");
            }
            if (RolePolicy.fixed(permission)) {
                throw new DomainException("permission_fixed", "Quyền quản lý người dùng chỉ thuộc về quản trị viên");
            }
            if (policy.permissionsOf(role).contains(permission) != granted) {
                store.set(role, permission, granted);
                publisher.publish(List.of(new RolePermissionChanged(UUID.randomUUID(), clock.instant(), actorId,
                        role.name(), permission.name(), granted)));
            }
            return null;
        });
    }
}
