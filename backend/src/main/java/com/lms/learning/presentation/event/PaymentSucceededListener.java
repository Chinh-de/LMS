package com.lms.learning.presentation.event;

import com.lms.learning.application.usecase.EnrollPaidStudent;
import com.lms.payment.contracts.PaymentSucceeded;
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
