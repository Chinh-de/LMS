package com.lms.engagement.application.usecase;

import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import java.time.Instant;
import java.util.UUID;

/** Ghi và xem nhật ký quản trị. */
public interface ManageAudit {

    record Item(Instant occurredAt, String actorName, String detail) {}

    void record(UUID eventId, Instant occurredAt, UUID actorId, String detail);

    PageResult<Item> list(UUID viewerId, UUID actorId, PageQuery page);
}
