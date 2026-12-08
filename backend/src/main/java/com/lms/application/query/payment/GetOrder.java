package com.lms.application.query.payment;

import com.lms.application.usecase.payment.OrderView;

import java.util.UUID;

/** Chủ đơn xem đơn của mình; người khác thì NotFoundException. */
public interface GetOrder {

    OrderView execute(UUID userId, UUID orderId);
}
