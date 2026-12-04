package com.lms.application.usecase.engagement;

import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import java.time.Instant;
import java.util.UUID;

/** Ghi và xem nhật ký quản trị. */
public interface ManageAudit {

    record Item(Instant occurredAt, String actorName, String detail) {}

    void record(UUID eventId, Instant occurredAt, UUID actorId, String detail);

    PageResult<Item> list(UUID viewerId, UUID actorId, PageQuery page);
}
