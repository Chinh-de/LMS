package com.lms.engagement.infrastructure.persistence;

import com.lms.engagement.application.port.AuditLog;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.UUID;

@Repository
class JdbcAuditLog implements AuditLog {

    private final JdbcTemplate jdbc;

    JdbcAuditLog(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void append(Entry entry) {
        jdbc.update("insert into engagement.audit_entries (id, occurred_at, actor_id, detail) values (?, ?, ?, ?)",
                entry.id(), Timestamp.from(entry.occurredAt()), entry.actorId(), entry.detail());
    }

    @Override
    public PageResult<Entry> recent(UUID actorId, PageQuery page) {
        // Ép kiểu để PostgreSQL biết kiểu của tham số null
        var filter = " where (cast(? as uuid) is null or actor_id = cast(? as uuid))";
        var items = jdbc.query("select * from engagement.audit_entries" + filter
                        + " order by occurred_at desc, id limit ? offset ?",
                (row, n) -> new Entry(row.getObject("id", UUID.class), row.getTimestamp("occurred_at").toInstant(),
                        row.getObject("actor_id", UUID.class), row.getString("detail")),
                actorId, actorId, page.size(), (long) page.page() * page.size());
        long total = jdbc.queryForObject("select count(*) from engagement.audit_entries" + filter,
                Long.class, actorId, actorId);
        return new PageResult<>(items, page.page(), page.size(), total);
    }
}
