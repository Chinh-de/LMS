package com.lms.engagement.application.usecase;

import com.lms.engagement.application.port.AuditLog;
import com.lms.identity.contracts.UserDirectory;
import com.lms.identity.contracts.UserPermissions;
import com.lms.identity.contracts.UserSummary;
import com.lms.shared.application.IdempotentConsumer;
import com.lms.shared.application.UnitOfWork;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import com.lms.shared.kernel.Permission;

import java.time.Instant;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public class AuditUseCases {

    public record Item(Instant occurredAt, String actorName, String detail) {}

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

    public void record(UUID eventId, Instant occurredAt, UUID actorId, String detail) {
        unitOfWork.execute(() -> {
            consumer.runOnce(eventId, "engagement.audit",
                    () -> log.append(new AuditLog.Entry(eventId, occurredAt, actorId, detail)));
            return null;
        });
    }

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
