package com.lms.infrastructure.notification.engagement;

import com.lms.application.port.engagement.NotificationChannel;
import com.lms.application.port.engagement.NotificationInbox;
import com.lms.domain.engagement.Notification;
import com.lms.application.api.identity.UserSummary;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.util.UUID;

/** Thông báo trong ứng dụng: ghi vào hộp thư và đọc lại từ đó. */
public class InAppChannel implements NotificationChannel, NotificationInbox {

    private final JdbcTemplate jdbc;

    public InAppChannel(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String name() {
        return "in-app";
    }

    @Override
    public void deliver(Notification n, UserSummary recipient) {
        jdbc.update("""
                insert into engagement.notifications (id, recipient_id, course_id, title, body, created_at)
                values (?, ?, ?, ?, ?, ?)""",
                n.id(), n.recipientId(), n.courseId(), n.title(), n.body(), Timestamp.from(n.createdAt()));
    }

    @Override
    public PageResult<Entry> find(UUID recipientId, PageQuery page) {
        long total = jdbc.queryForObject(
                "select count(*) from engagement.notifications where recipient_id = ?", Long.class, recipientId);
        var items = jdbc.query("""
                select * from engagement.notifications where recipient_id = ?
                order by created_at desc, id limit ? offset ?""",
                (row, index) -> new Entry(row.getObject("id", UUID.class),
                        row.getObject("course_id", UUID.class), row.getString("title"), row.getString("body"),
                        row.getTimestamp("created_at").toInstant(), row.getTimestamp("read_at") != null),
                recipientId, page.size(), (long) page.page() * page.size());
        return new PageResult<>(items, page.page(), page.size(), total);
    }

    @Override
    public long unreadCount(UUID recipientId) {
        return jdbc.queryForObject("""
                select count(*) from engagement.notifications where recipient_id = ? and read_at is null""",
                Long.class, recipientId);
    }

    @Override
    public void markRead(UUID recipientId, UUID notificationId) {
        jdbc.update("""
                update engagement.notifications set read_at = now()
                where id = ? and recipient_id = ? and read_at is null""", notificationId, recipientId);
    }
}
