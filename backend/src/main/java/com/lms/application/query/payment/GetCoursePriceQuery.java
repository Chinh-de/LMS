package com.lms.application.query.payment;

import com.lms.application.port.payment.CoursePriceRepository;

import java.util.UUID;

public class GetCoursePriceQuery implements GetCoursePrice {

    private final CoursePriceRepository prices;

    public GetCoursePriceQuery(CoursePriceRepository prices) {
        this.prices = prices;
    }

    @Override
    public long execute(UUID courseId) {
        return prices.amountOf(courseId).orElse(0);
    }
}
