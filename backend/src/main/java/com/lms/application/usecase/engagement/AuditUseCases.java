package com.lms.application.usecase.engagement;

import com.lms.application.port.engagement.AuditLog;
import com.lms.application.api.identity.UserDirectory;
import com.lms.application.api.identity.UserPermissions;
import com.lms.application.api.identity.UserSummary;
import com.lms.application.shared.IdempotentConsumer;
import com.lms.application.shared.UnitOfWork;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import com.lms.kernel.Permission;

import java.time.Instant;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public class AuditUseCases implements ManageAudit {

    private final AuditLog log;
    private final UserDirectory users;
    private final UserPermissions permissions;
    private final IdempotentConsumer consumer;
    private final UnitOfWork unitOfWork;

    public AuditUseCases(AuditLog log, UserDirectory users, UserPermissions permissions,
                         IdempotentConsumer consumer, UnitOfWork unitOfWork) {
        this.log = log;
        this.users = users;
        this.permissions = permissions;
        this.consumer = consumer;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void record(UUID eventId, Instant occurredAt, UUID actorId, String detail) {
        unitOfWork.execute(() -> {
            consumer.runOnce(eventId, "engagement.audit",
                    () -> log.append(new AuditLog.Entry(eventId, occurredAt, actorId, detail)));
            return null;
        });
    }

    @Override
    public PageResult<Item> list(UUID viewerId, UUID actorId, PageQuery page) {
        if (!permissions.allows(viewerId, Permission.USER_MANAGE)) {
            throw new ForbiddenException("admin_required", "Chỉ admin được xem nhật ký");
        }
        var found = log.recent(actorId, page);
        var names = users.findByIds(found.items().stream().map(AuditLog.Entry::actorId).distinct().toList())
                .stream().collect(Collectors.toMap(UserSummary::id, Function.identity()));
        return new PageResult<>(found.items().stream()
                .map(e -> new Item(e.occurredAt(),
                        names.containsKey(e.actorId()) ? names.get(e.actorId()).displayName() : "", e.detail()))
                .toList(), found.page(), found.size(), found.total());
    }
}
