package com.lms.presentation.event.learning;

import com.lms.application.usecase.learning.EnrollPaidStudent;
import com.lms.application.event.payment.PaymentSucceeded;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class PaymentSucceededListener {

    private final EnrollPaidStudent enrollPaidStudent;

    PaymentSucceededListener(EnrollPaidStudent enrollPaidStudent) {
        this.enrollPaidStudent = enrollPaidStudent;
    }

    @ApplicationModuleListener(id = "learning.on-payment-succeeded")
    void on(PaymentSucceeded event) {
        enrollPaidStudent.execute(
                new EnrollPaidStudent.Command(event.eventId(), event.userId(), event.courseId()));
    }
}
