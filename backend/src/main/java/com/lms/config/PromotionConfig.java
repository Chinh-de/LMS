package com.lms.config;

import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.identity.UserPermissions;
import com.lms.application.api.payment.DiscountPolicy;
import com.lms.application.port.promotion.CouponRepository;
import com.lms.application.port.promotion.RedemptionRepository;
import com.lms.application.query.promotion.CouponDiscountPolicy;
import com.lms.application.shared.IdempotentConsumer;
import com.lms.application.shared.UnitOfWork;
import com.lms.application.usecase.promotion.CouponUseCases;
import com.lms.application.usecase.promotion.ManageCoupons;
import com.lms.application.usecase.promotion.RecordRedemption;
import com.lms.application.usecase.promotion.RecordRedemptionUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Nối port với adapter và khai báo bean use case của module promotion. */
@Configuration(proxyBeanMethods = false)
class PromotionConfig {

    @Bean
    ManageCoupons manageCoupons(CouponRepository coupons, RedemptionRepository redemptions,
                                CourseSummaryQuery courses, UnitOfWork unitOfWork, UserPermissions permissions) {
        return new CouponUseCases(coupons, redemptions, courses, unitOfWork, permissions);
    }

    @Bean
    DiscountPolicy discountPolicy(CouponRepository coupons, RedemptionRepository redemptions, Clock clock) {
        return new CouponDiscountPolicy(coupons, redemptions, clock);
    }

    @Bean
    RecordRedemption recordRedemption(CouponRepository coupons, RedemptionRepository redemptions,
                                      IdempotentConsumer consumer, UnitOfWork unitOfWork, Clock clock) {
        return new RecordRedemptionUseCase(coupons, redemptions, consumer, unitOfWork, clock);
    }
}
