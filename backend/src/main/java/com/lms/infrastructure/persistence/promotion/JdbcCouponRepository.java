package com.lms.infrastructure.persistence.promotion;

import com.lms.application.port.promotion.CouponRepository;
import com.lms.domain.promotion.Coupon;
import com.lms.domain.promotion.DiscountType;
import com.lms.kernel.ConflictException;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcCouponRepository implements CouponRepository {

    private static final RowMapper<Coupon> ROW = (row, index) -> coupon(row);

    private final JdbcTemplate jdbc;

    JdbcCouponRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Coupon> findById(UUID id) {
        return jdbc.query("select * from coupons where id = ?", ROW, id).stream().findFirst();
    }

    @Override
    public Optional<Coupon> findByCode(String code) {
        return jdbc.query("select * from coupons where code = ?", ROW, code).stream().findFirst();
    }

    @Override
    public boolean existsByCode(String code) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "select exists (select 1 from coupons where code = ?)", Boolean.class, code));
    }

    @Override
    public void add(Coupon c) {
        try {
            jdbc.update("""
                    insert into coupons
                    (id, code, type, value, starts_at, ends_at, max_uses, course_id, active, version)
                    values (?, ?, ?, ?, ?, ?, ?, ?, ?, 0)""",
                    c.id(), c.code(), c.type().name(), c.value(), Timestamp.from(c.startsAt()),
                    Timestamp.from(c.endsAt()), c.maxUses(), c.courseId(), c.active());
        } catch (DuplicateKeyException e) {
            throw new ConflictException("coupon_code_taken", "Mã " + c.code() + " đã tồn tại");
        }
    }

    /** Chỉ trạng thái bật/tắt thay đổi được; version chặn hai lần sửa đè lên nhau. */
    @Override
    public void save(Coupon c) {
        int updated = jdbc.update("update coupons set active = ?, version = version + 1 where id = ? and version = ?",
                c.active(), c.id(), c.version());
        if (updated == 0) {
            throw new ConflictException("coupon_changed", "Mã vừa được người khác sửa, hãy tải lại");
        }
    }

    @Override
    public PageResult<Listed> list(PageQuery page) {
        long total = jdbc.queryForObject("select count(*) from coupons", Long.class);
        var items = jdbc.query("""
                select c.*, (select count(*) from redemptions r where r.coupon_id = c.id) as used
                from coupons c order by c.starts_at desc, c.code limit ? offset ?""",
                (row, index) -> new Listed(coupon(row), row.getLong("used")),
                page.size(), (long) page.page() * page.size());
        return new PageResult<>(items, page.page(), page.size(), total);
    }

    private static Coupon coupon(ResultSet row) throws SQLException {
        return Coupon.restore(row.getObject("id", UUID.class), row.getString("code"),
                DiscountType.valueOf(row.getString("type")), row.getLong("value"),
                row.getTimestamp("starts_at").toInstant(), row.getTimestamp("ends_at").toInstant(),
                row.getObject("max_uses", Integer.class), row.getObject("course_id", UUID.class),
                row.getBoolean("active"), row.getLong("version"));
    }
}
