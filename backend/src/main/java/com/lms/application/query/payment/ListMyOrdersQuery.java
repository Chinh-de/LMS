package com.lms.application.query.payment;

import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.port.payment.OrderRepository;
import com.lms.application.usecase.payment.OrderView;
import com.lms.application.usecase.payment.OrderViews;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.time.Clock;
import java.util.UUID;

public class ListMyOrdersQuery implements ListMyOrders {

    private final OrderRepository orders;
    private final CourseSummaryQuery courses;
    private final Clock clock;

    public ListMyOrdersQuery(OrderRepository orders, CourseSummaryQuery courses, Clock clock) {
        this.orders = orders;
        this.courses = courses;
        this.clock = clock;
    }

    @Override
    public PageResult<OrderView> execute(UUID userId, PageQuery page) {
        var found = orders.findByUser(userId, page);
        return new PageResult<>(OrderViews.of(found.items(), courses, clock), found.page(), found.size(), found.total());
    }
}
