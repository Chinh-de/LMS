package com.lms.application.query.payment;

import com.lms.application.usecase.payment.OrderView;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.util.UUID;

public interface ListMyOrders {

    PageResult<OrderView> execute(UUID userId, PageQuery page);
}
