package com.lms.engagement.infrastructure.notification;

import com.lms.engagement.application.port.EmailOutbox;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcEmailOutbox implements EmailOutbox {

    private static final int MAX_ATTEMPTS = 5;

    private final JdbcTemplate jdbc;

    JdbcEmailOutbox(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void enqueue(Email email) {
        jdbc.update("insert into engagement.email_outbox (id, address, subject, body) values (?, ?, ?, ?)",
                email.id(), email.address(), email.subject(), email.body());
    }

    @Override
    public Optional<Email> claimNext() {
        return jdbc.query("""
                select id, address, subject, body from engagement.email_outbox
                where sent_at is null and attempts < ? and next_attempt_at <= now()
                order by next_attempt_at, id limit 1 for update skip locked""",
                (row, index) -> new Email(row.getObject("id", UUID.class), row.getString("address"),
                        row.getString("subject"), row.getString("body")),
                MAX_ATTEMPTS).stream().findFirst();
    }

    @Override
    public void markSent(UUID id) {
        jdbc.update("update engagement.email_outbox set sent_at = now() where id = ?", id);
    }

    @Override
    public void markFailed(UUID id, String error) {
        jdbc.update("""
                update engagement.email_outbox set attempts = attempts + 1, last_error = left(?, 500),
                    next_attempt_at = now() + make_interval(mins => attempts + 1)
                where id = ?""", error, id);
    }
}
