package com.lms.application.query.promotion;

import com.lms.application.api.payment.DiscountPolicy;
import com.lms.application.port.promotion.InMemoryPromotionStore;
import com.lms.domain.promotion.Coupon;
import com.lms.domain.promotion.DiscountType;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CouponDiscountPolicyTest {

    private static final Instant START = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant END = Instant.parse("2026-12-31T00:00:00Z");
    private static final long PRICE = 500_000;

    private final UUID buyer = UUID.randomUUID();
    private final UUID courseId = UUID.randomUUID();
    private final InMemoryPromotionStore store = new InMemoryPromotionStore();
    private Clock clock = Clock.fixed(Instant.parse("2026-12-10T00:00:00Z"), ZoneOffset.UTC);

    private DiscountPolicy policy() {
        return new CouponDiscountPolicy(store, store, clock);
    }

    private Coupon saved(Integer maxUses, UUID course) {
        var coupon = Coupon.create("SALE20", DiscountType.PERCENT, 20, START, END, maxUses, course);
        store.add(coupon);
        return coupon;
    }

    @Test
    void validCouponGivesDiscount() {
        saved(null, null);

        assertThat(policy().discountFor("SALE20", buyer, courseId, PRICE))
                .contains(new DiscountPolicy.Discount("SALE20", 100_000));
    }

    @Test
    void codeIsMatchedIgnoringCase() {
        saved(null, null);

        assertThat(policy().discountFor(" sale20 ", buyer, courseId, PRICE))
                .contains(new DiscountPolicy.Discount("SALE20", 100_000));
    }

    @Test
    void emptyForUnknownOrMissingCode() {
        saved(null, null);

        assertThat(policy().discountFor("NOPE1234", buyer, courseId, PRICE)).isEmpty();
        assertThat(policy().discountFor(null, buyer, courseId, PRICE)).isEmpty();
        assertThat(policy().discountFor("  ", buyer, courseId, PRICE)).isEmpty();
    }

    @Test
    void emptyForDisabledCoupon() {
        var coupon = saved(null, null);
        coupon.disable();
        store.save(coupon);

        assertThat(policy().discountFor("SALE20", buyer, courseId, PRICE)).isEmpty();
    }

    @Test
    void emptyOutsidePeriod() {
        saved(null, null);

        clock = Clock.fixed(END, ZoneOffset.UTC);
        assertThat(policy().discountFor("SALE20", buyer, courseId, PRICE)).isEmpty();
        clock = Clock.fixed(START.minusSeconds(1), ZoneOffset.UTC);
        assertThat(policy().discountFor("SALE20", buyer, courseId, PRICE)).isEmpty();
    }

    @Test
    void emptyWhenMaxUsesReached() {
        var coupon = saved(1, null);
        store.redeem(coupon.id(), UUID.randomUUID());

        assertThat(policy().discountFor("SALE20", buyer, courseId, PRICE)).isEmpty();
    }

    @Test
    void emptyForAnotherCourse() {
        saved(null, courseId);

        assertThat(policy().discountFor("SALE20", buyer, UUID.randomUUID(), PRICE)).isEmpty();
        assertThat(policy().discountFor("SALE20", buyer, courseId, PRICE)).isPresent();
    }

    // Luật 4: mỗi người dùng một mã nhiều nhất một lần

    @Test
    void emptyWhenBuyerAlreadyUsedCoupon() {
        var coupon = saved(null, null);
        store.redeem(coupon.id(), buyer);

        assertThat(policy().discountFor("SALE20", buyer, courseId, PRICE)).isEmpty();
        assertThat(policy().discountFor("SALE20", UUID.randomUUID(), courseId, PRICE)).isPresent();
    }
}
