package com.lms.application.query.payment;

import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.port.payment.OrderRepository;
import com.lms.application.usecase.payment.OrderView;
import com.lms.application.usecase.payment.OrderViews;
import com.lms.kernel.NotFoundException;

import java.time.Clock;
import java.util.UUID;

public class GetOrderQuery implements GetOrder {

    private final OrderRepository orders;
    private final CourseSummaryQuery courses;
    private final Clock clock;

    public GetOrderQuery(OrderRepository orders, CourseSummaryQuery courses, Clock clock) {
        this.orders = orders;
        this.courses = courses;
        this.clock = clock;
    }

    @Override
    public OrderView execute(UUID userId, UUID orderId) {
        var order = orders.findById(orderId).filter(o -> o.userId().equals(userId))
                .orElseThrow(() -> new NotFoundException("order_not_found", "Không tìm thấy đơn"));
        return OrderViews.of(order, courses, clock);
    }
}
