package com.lms.infrastructure.stub.payment;

import com.lms.application.api.payment.CoursePurchases;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.UUID;

/** STUB: mọi khóa miễn phí. Viết bản thật thì xóa file này. */
@Configuration(proxyBeanMethods = false)
class PaymentStubs {

    @Bean
    CoursePurchases stubCoursePurchases() {
        return new CoursePurchases() {
            @Override
            public boolean requiresPayment(UUID courseId) {
                return false;
            }

            @Override
            public boolean hasPaid(UUID userId, UUID courseId) {
                return false;
            }
        };
    }
}
