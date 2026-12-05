package com.lms.application.usecase.promotion;

import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.time.Instant;
import java.util.UUID;

/** Quản lý mã giảm giá; cần quyền {@code PROMOTION_MANAGE}. */
public interface ManageCoupons {

    /** {@code type} là PERCENT hoặc AMOUNT; {@code maxUses} null là không giới hạn; {@code courseId} null là mọi khóa. */
    record CreateCommand(UUID actorId, String code, String type, long value, Instant startsAt, Instant endsAt,
                         Integer maxUses, UUID courseId) {}

    record CouponView(UUID id, String code, String type, long value, Instant startsAt, Instant endsAt,
                      Integer maxUses, UUID courseId, boolean active, long used) {}

    CouponView create(CreateCommand command);

    CouponView disable(UUID actorId, UUID couponId);

    PageResult<CouponView> list(UUID actorId, PageQuery page);
}
