package com.lms.shared.infrastructure.events;

import com.lms.shared.application.IdempotentConsumer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

@Component
class JdbcIdempotentConsumer implements IdempotentConsumer {

    private final JdbcTemplate jdbc;

    JdbcIdempotentConsumer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void runOnce(UUID eventId, String consumer, Runnable action) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("runOnce must be called inside a transaction");
        }
        // Khóa chính chặn cả hai lần giao chạy đồng thời: lần sau chờ lần trước commit hoặc rollback
        int inserted = jdbc.update("""
                insert into shared.processed_events (event_id, consumer, processed_at)
                values (?, ?, now()) on conflict do nothing""", eventId, consumer);
        if (inserted == 1) {
            action.run();
        }
    }
}
