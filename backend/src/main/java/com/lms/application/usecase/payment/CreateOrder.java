package com.lms.application.usecase.payment;

import java.util.UUID;

/** Học viên mua khóa. Gọi lại khi còn đơn PENDING thì trả đơn cũ. Giá cuối 0 thì đơn PAID ngay. */
public interface CreateOrder {

    /** {@code couponCode} có thể null. */
    record Command(UUID userId, UUID courseId, String couponCode) {}

    record Result(OrderView order, String checkoutUrl) {}

    Result execute(Command command);
}
