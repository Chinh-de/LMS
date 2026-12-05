package com.lms.infrastructure.persistence.promotion;

import com.lms.application.port.promotion.RedemptionRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.UUID;

@Repository
class JdbcRedemptionRepository implements RedemptionRepository {

    private final JdbcTemplate jdbc;

    JdbcRedemptionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long countByCoupon(UUID couponId) {
        return jdbc.queryForObject("select count(*) from redemptions where coupon_id = ?", Long.class, couponId);
    }

    @Override
    public boolean hasRedeemed(UUID couponId, UUID userId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "select exists (select 1 from redemptions where coupon_id = ? and user_id = ?)",
                Boolean.class, couponId, userId));
    }

    @Override
    public void add(Redemption r) {
        jdbc.update("""
                insert into redemptions (order_id, coupon_id, user_id, course_id, redeemed_at)
                values (?, ?, ?, ?, ?) on conflict (order_id) do nothing""",
                r.orderId(), r.couponId(), r.userId(), r.courseId(), Timestamp.from(r.redeemedAt()));
    }
}
