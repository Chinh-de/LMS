package com.lms.infrastructure.stub.promotion;

import com.lms.application.api.payment.DiscountPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Optional;

/** STUB: không mã nào hợp lệ. Viết bản thật thì xóa file này. */
@Configuration(proxyBeanMethods = false)
class PromotionStubs {

    @Bean
    DiscountPolicy stubDiscountPolicy() {
        return (code, userId, courseId, priceVnd) -> Optional.empty();
    }
}
