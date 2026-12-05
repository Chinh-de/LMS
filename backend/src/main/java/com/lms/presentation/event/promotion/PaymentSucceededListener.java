package com.lms.presentation.event.promotion;

import com.lms.application.event.payment.PaymentSucceeded;
import com.lms.application.usecase.promotion.RecordRedemption;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component("promotionPaymentSucceededListener")
class PaymentSucceededListener {

    private final RecordRedemption recordRedemption;

    PaymentSucceededListener(RecordRedemption recordRedemption) {
        this.recordRedemption = recordRedemption;
    }

    @ApplicationModuleListener(id = "promotion.on-payment-succeeded")
    void on(PaymentSucceeded event) {
        recordRedemption.execute(new RecordRedemption.Command(event.eventId(), event.orderId(), event.userId(),
                event.courseId(), event.couponCode()));
    }
}
