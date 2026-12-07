package com.lms.application.port.payment;

import com.lms.domain.payment.Order;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository {

    Optional<Order> findById(UUID id);

    /** Đơn PENDING duy nhất của người này cho khóa này. */
    Optional<Order> findPending(UUID userId, UUID courseId);

    boolean existsPaid(UUID userId, UUID courseId);

    /** Ném ConflictException nếu người này đã có đơn PENDING cho khóa, kể cả khi hai request đến cùng lúc. */
    void add(Order order);

    /** Thất bại nếu phiên bản đã đổi kể từ lúc đọc. */
    void save(Order order);

    /** Mới nhất trước. */
    PageResult<Order> findByUser(UUID userId, PageQuery page);
}
