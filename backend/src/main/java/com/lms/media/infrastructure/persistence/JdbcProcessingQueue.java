package com.lms.media.infrastructure.persistence;

import com.lms.media.application.port.ProcessingQueue;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Hàng đợi ngay trên bảng asset. {@code for update skip locked} để hai worker không nhận trùng.
 * Các cột hàng đợi không nằm trong entity JPA nên lưu asset không ghi đè chúng.
 */
@Repository
class JdbcProcessingQueue implements ProcessingQueue {

    private final JdbcTemplate jdbc;

    JdbcProcessingQueue(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Job> claimNext(Duration lease, int maxAttempts) {
        return jdbc.query("""
                        update media.assets set claimed_until = now() + make_interval(secs => ?),
                                                attempts = attempts + 1
                        where id = (
                            select id from media.assets
                            where status = 'PROCESSING' and attempts < ?
                              and (claimed_until is null or claimed_until < now())
                            order by created_at, id
                            for update skip locked
                            limit 1)
                        returning id, attempts""",
                        (row, n) -> new Job(row.getObject("id", UUID.class), row.getInt("attempts")),
                        (double) lease.toSeconds(), maxAttempts)
                .stream().findFirst();
    }

    @Override
    public List<UUID> findAbandoned(int maxAttempts) {
        return jdbc.queryForList("""
                select id from media.assets
                where status = 'PROCESSING' and attempts >= ?
                  and (claimed_until is null or claimed_until < now())""", UUID.class, maxAttempts);
    }

    @Override
    public void release(UUID assetId, Duration delay) {
        jdbc.update("update media.assets set claimed_until = now() + make_interval(secs => ?) where id = ?",
                (double) delay.toSeconds(), assetId);
    }

    @Override
    public void reset(UUID assetId) {
        jdbc.update("update media.assets set claimed_until = null, attempts = 0 where id = ?", assetId);
    }
}
