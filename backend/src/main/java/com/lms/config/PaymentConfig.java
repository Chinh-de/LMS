package com.lms.config;

import com.lms.application.api.course.CourseMembershipQuery;
import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.identity.UserPermissions;
import com.lms.application.api.payment.CoursePurchases;
import com.lms.application.api.payment.DiscountPolicy;
import com.lms.application.port.payment.CoursePriceRepository;
import com.lms.application.port.payment.OrderRepository;
import com.lms.application.port.payment.PaymentGateway;
import com.lms.application.query.payment.CoursePurchasesQuery;
import com.lms.application.query.payment.GetCoursePrice;
import com.lms.application.query.payment.GetCoursePriceQuery;
import com.lms.application.query.payment.GetOrder;
import com.lms.application.query.payment.GetOrderQuery;
import com.lms.application.query.payment.ListMyOrders;
import com.lms.application.query.payment.ListMyOrdersQuery;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.application.usecase.payment.CreateOrder;
import com.lms.application.usecase.payment.CreateOrderUseCase;
import com.lms.application.usecase.payment.ProcessPaymentWebhook;
import com.lms.application.usecase.payment.ProcessPaymentWebhookUseCase;
import com.lms.application.usecase.payment.SetCoursePrice;
import com.lms.application.usecase.payment.SetCoursePriceUseCase;
import com.lms.application.usecase.payment.SimulatePayment;
import com.lms.application.usecase.payment.SimulatePaymentUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Nối port với adapter và khai báo bean use case của module payment. */
@Configuration(proxyBeanMethods = false)
class PaymentConfig {

    @Bean
    SetCoursePrice setCoursePrice(CourseMembershipQuery memberships, CoursePriceRepository prices, Clock clock) {
        return new SetCoursePriceUseCase(memberships, prices, clock);
    }

    @Bean
    CreateOrder createOrder(UserPermissions permissions, CourseSummaryQuery courses, CoursePriceRepository prices,
                            OrderRepository orders, DiscountPolicy discounts, PaymentGateway gateway,
                            UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        return new CreateOrderUseCase(permissions, courses, prices, orders, discounts, gateway, unitOfWork,
                publisher, clock);
    }

    @Bean
    ProcessPaymentWebhook processPaymentWebhook(PaymentGateway gateway, OrderRepository orders,
                                                UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        return new ProcessPaymentWebhookUseCase(gateway, orders, unitOfWork, publisher, clock);
    }

    @Bean
    SimulatePayment simulatePayment(PaymentGateway gateway, OrderRepository orders, ProcessPaymentWebhook webhook,
                                    CourseSummaryQuery courses, Clock clock) {
        return new SimulatePaymentUseCase(gateway, orders, webhook, courses, clock);
    }

    @Bean
    GetCoursePrice getCoursePrice(CoursePriceRepository prices) {
        return new GetCoursePriceQuery(prices);
    }

    @Bean
    GetOrder getOrder(OrderRepository orders, CourseSummaryQuery courses, Clock clock) {
        return new GetOrderQuery(orders, courses, clock);
    }

    @Bean
    ListMyOrders listMyOrders(OrderRepository orders, CourseSummaryQuery courses, Clock clock) {
        return new ListMyOrdersQuery(orders, courses, clock);
    }

    @Bean
    CoursePurchases coursePurchases(CoursePriceRepository prices, OrderRepository orders) {
        return new CoursePurchasesQuery(prices, orders);
    }
}
