package com.lms.application.query.promotion;

import com.lms.application.api.payment.DiscountPolicy;
import com.lms.application.port.promotion.CouponRepository;
import com.lms.application.port.promotion.RedemptionRepository;
import com.lms.domain.promotion.Coupon;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

/** Trả lời payment một mã có dùng được không. Chỉ đọc; lượt dùng ghi khi nghe {@code PaymentSucceeded}. */
public class CouponDiscountPolicy implements DiscountPolicy {

    private final CouponRepository coupons;
    private final RedemptionRepository redemptions;
    private final Clock clock;

    public CouponDiscountPolicy(CouponRepository coupons, RedemptionRepository redemptions, Clock clock) {
        this.coupons = coupons;
        this.redemptions = redemptions;
        this.clock = clock;
    }

    @Override
    public Optional<Discount> discountFor(String code, UUID userId, UUID courseId, long priceVnd) {
        var normalized = Coupon.normalize(code);
        if (normalized == null || normalized.isEmpty()) {
            return Optional.empty();
        }
        return coupons.findByCode(normalized)
                .filter(c -> c.redeemableFor(courseId, clock.instant(), redemptions.countByCoupon(c.id())))
                .filter(c -> !redemptions.hasRedeemed(c.id(), userId))
                .map(c -> new Discount(c.code(), c.discountOn(priceVnd)));
    }
}
