package com.lms.application.query.payment;

import com.lms.application.api.payment.CoursePurchases;
import com.lms.application.port.payment.CoursePriceRepository;
import com.lms.application.port.payment.OrderRepository;

import java.util.UUID;

public class CoursePurchasesQuery implements CoursePurchases {

    private final CoursePriceRepository prices;
    private final OrderRepository orders;

    public CoursePurchasesQuery(CoursePriceRepository prices, OrderRepository orders) {
        this.prices = prices;
        this.orders = orders;
    }

    @Override
    public boolean requiresPayment(UUID courseId) {
        return prices.amountOf(courseId).orElse(0) > 0;
    }

    @Override
    public boolean hasPaid(UUID userId, UUID courseId) {
        return orders.existsPaid(userId, courseId);
    }
}
