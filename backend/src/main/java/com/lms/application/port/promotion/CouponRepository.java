package com.lms.application.port.promotion;

import com.lms.domain.promotion.Coupon;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.util.Optional;
import java.util.UUID;

public interface CouponRepository {

    /** Một mã cùng số lượt đã dùng, đọc trong một lần để hiển thị danh sách. */
    record Listed(Coupon coupon, long used) {}

    Optional<Coupon> findById(UUID id);

    /** {@code code} đã chuẩn hóa bằng {@link Coupon#normalize}. */
    Optional<Coupon> findByCode(String code);

    boolean existsByCode(String code);

    /** Ném ConflictException nếu trùng mã. */
    void add(Coupon coupon);

    void save(Coupon coupon);

    PageResult<Listed> list(PageQuery page);
}
