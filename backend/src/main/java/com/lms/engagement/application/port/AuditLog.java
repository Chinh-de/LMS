package com.lms.engagement.application.port;

import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.time.Instant;
import java.util.UUID;

/** Nhật ký chỉ thêm, không sửa, không xóa. */
public interface AuditLog {

    record Entry(UUID id, Instant occurredAt, UUID actorId, String detail) {}

    void append(Entry entry);

    /** Mới nhất đứng trước. {@code actorId} bằng null nghĩa là mọi người. */
    PageResult<Entry> recent(UUID actorId, PageQuery page);
}
