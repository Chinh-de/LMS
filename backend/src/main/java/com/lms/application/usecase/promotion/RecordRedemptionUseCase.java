package com.lms.application.usecase.promotion;

import com.lms.application.port.promotion.CouponRepository;
import com.lms.application.port.promotion.RedemptionRepository;
import com.lms.application.port.promotion.RedemptionRepository.Redemption;
import com.lms.application.shared.IdempotentConsumer;
import com.lms.application.shared.UnitOfWork;
import com.lms.domain.promotion.Coupon;

import java.time.Clock;

/**
 * Tiền đã trả nên ghi lượt dùng kể cả khi mã vừa bị tắt hay hết hạn. Event lặp bị chặn bởi
 * {@link IdempotentConsumer}; đơn lặp trong event khác bị chặn bởi khóa {@code orderId}.
 */
public class RecordRedemptionUseCase implements RecordRedemption {

    private final CouponRepository coupons;
    private final RedemptionRepository redemptions;
    private final IdempotentConsumer consumer;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public RecordRedemptionUseCase(CouponRepository coupons, RedemptionRepository redemptions,
                                   IdempotentConsumer consumer, UnitOfWork unitOfWork, Clock clock) {
        this.coupons = coupons;
        this.redemptions = redemptions;
        this.consumer = consumer;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public void execute(Command command) {
        if (command.couponCode() == null) {
            return;
        }
        unitOfWork.execute(() -> {
            consumer.runOnce(command.eventId(), "promotion.record-redemption", () ->
                    coupons.findByCode(Coupon.normalize(command.couponCode())).ifPresent(coupon ->
                            redemptions.add(new Redemption(command.orderId(), coupon.id(), command.userId(),
                                    command.courseId(), clock.instant()))));
            return null;
        });
    }
}
