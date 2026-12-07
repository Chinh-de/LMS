package com.lms.application.usecase.payment;

import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.domain.payment.Order;

import java.time.Clock;
import java.util.List;
import java.util.stream.Collectors;

/** Dựng {@link OrderView}: lấy tên khóa từ course, trạng thái đã tính hết hạn theo đồng hồ. */
public final class OrderViews {

    private OrderViews() {
    }

    public static List<OrderView> of(List<Order> orders, CourseSummaryQuery courses, Clock clock) {
        var titles = courses.summaries(orders.stream().map(Order::courseId).distinct().toList()).stream()
                .collect(Collectors.toMap(CourseSummaryQuery.CourseSummary::courseId,
                        CourseSummaryQuery.CourseSummary::title));
        return orders.stream().map(o -> new OrderView(o.id(), o.courseId(), titles.getOrDefault(o.courseId(), ""),
                o.priceVnd(), o.discountVnd(), o.amountVnd(), o.couponCode(),
                o.statusAt(clock.instant()).name(), o.createdAt())).toList();
    }

    public static OrderView of(Order order, CourseSummaryQuery courses, Clock clock) {
        return of(List.of(order), courses, clock).get(0);
    }
}
