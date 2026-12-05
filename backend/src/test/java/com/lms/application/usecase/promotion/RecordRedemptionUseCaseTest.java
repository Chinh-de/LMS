package com.lms.application.usecase.promotion;

import com.lms.application.port.promotion.InMemoryPromotionStore;
import com.lms.application.shared.IdempotentConsumer;
import com.lms.application.shared.UnitOfWork;
import com.lms.domain.promotion.Coupon;
import com.lms.domain.promotion.DiscountType;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/** Luật 5: lượt dùng ghi khi nhận PaymentSucceeded có couponCode; một orderId chỉ ghi một lượt. */
class RecordRedemptionUseCaseTest {

    private final UUID buyer = UUID.randomUUID();
    private final UUID courseId = UUID.randomUUID();
    private final InMemoryPromotionStore store = new InMemoryPromotionStore();
    private final Set<UUID> handled = new HashSet<>();
    private final IdempotentConsumer consumer = (eventId, name, work) -> {
        if (handled.add(eventId)) {
            work.run();
        }
    };
    private final UnitOfWork unitOfWork = new UnitOfWork() {
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };
    private final RecordRedemption record = new RecordRedemptionUseCase(store, store, consumer, unitOfWork,
            Clock.fixed(Instant.parse("2026-12-10T00:00:00Z"), ZoneOffset.UTC));
    private final Coupon coupon = Coupon.create("SALE20", DiscountType.PERCENT, 20,
            Instant.parse("2026-12-01T00:00:00Z"), Instant.parse("2026-12-31T00:00:00Z"), null, null);

    {
        store.add(coupon);
    }

    private RecordRedemption.Command paid(UUID eventId, UUID orderId, String code) {
        return new RecordRedemption.Command(eventId, orderId, buyer, courseId, code);
    }

    @Test
    void paymentWithCouponRecordsOneUse() {
        record.execute(paid(UUID.randomUUID(), UUID.randomUUID(), "sale20"));

        assertThat(store.countByCoupon(coupon.id())).isEqualTo(1);
        assertThat(store.hasRedeemed(coupon.id(), buyer)).isTrue();
    }

    @Test
    void sameEventDeliveredTwiceRecordsOnce() {
        var command = paid(UUID.randomUUID(), UUID.randomUUID(), "SALE20");

        record.execute(command);
        record.execute(command);

        assertThat(store.countByCoupon(coupon.id())).isEqualTo(1);
    }

    @Test
    void sameOrderInDifferentEventsRecordsOnce() {
        var orderId = UUID.randomUUID();

        record.execute(paid(UUID.randomUUID(), orderId, "SALE20"));
        record.execute(paid(UUID.randomUUID(), orderId, "SALE20"));

        assertThat(store.countByCoupon(coupon.id())).isEqualTo(1);
    }

    @Test
    void paymentWithoutCouponRecordsNothing() {
        record.execute(paid(UUID.randomUUID(), UUID.randomUUID(), null));

        assertThat(store.countByCoupon(coupon.id())).isZero();
    }

    @Test
    void unknownCodeIsIgnored() {
        record.execute(paid(UUID.randomUUID(), UUID.randomUUID(), "GONE1234"));

        assertThat(store.countByCoupon(coupon.id())).isZero();
    }

    @Test
    void disabledCouponStillRecordsBecauseThePaymentAlreadyUsedIt() {
        coupon.disable();
        store.save(coupon);

        record.execute(paid(UUID.randomUUID(), UUID.randomUUID(), "SALE20"));

        assertThat(store.countByCoupon(coupon.id())).isEqualTo(1);
    }
}
