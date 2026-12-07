package com.lms.application.usecase.payment;

import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.identity.UserPermissions;
import com.lms.application.api.payment.DiscountPolicy;
import com.lms.application.event.payment.PaymentSucceeded;
import com.lms.application.port.payment.CoursePriceRepository;
import com.lms.application.port.payment.OrderRepository;
import com.lms.application.port.payment.PaymentGateway;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.domain.payment.Order;
import com.lms.domain.payment.OrderStatus;
import com.lms.kernel.ConflictException;
import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;
import com.lms.kernel.Permission;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class CreateOrderUseCase implements CreateOrder {

    private final UserPermissions permissions;
    private final CourseSummaryQuery courses;
    private final CoursePriceRepository prices;
    private final OrderRepository orders;
    private final DiscountPolicy discounts;
    private final PaymentGateway gateway;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public CreateOrderUseCase(UserPermissions permissions, CourseSummaryQuery courses, CoursePriceRepository prices,
                              OrderRepository orders, DiscountPolicy discounts, PaymentGateway gateway,
                              UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        this.permissions = permissions;
        this.courses = courses;
        this.prices = prices;
        this.orders = orders;
        this.discounts = discounts;
        this.gateway = gateway;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Override
    public Result execute(Command command) {
        return unitOfWork.execute(() -> {
            UUID userId = command.userId();
            UUID courseId = command.courseId();
            if (!permissions.allows(userId, Permission.COURSE_ENROLL)) {
                throw new ForbiddenException("student_required", "Chỉ tài khoản học viên được mua khóa");
            }
            if (courses.summaries(List.of(courseId)).stream().noneMatch(CourseSummaryQuery.CourseSummary::published)) {
                throw new NotFoundException("course_not_found", "Không tìm thấy khóa học");
            }
            long price = prices.amountOf(courseId).orElse(0);
            if (price == 0) {
                throw new ConflictException("course_free", "Khóa này miễn phí, không cần đơn");
            }
            if (orders.existsPaid(userId, courseId)) {
                throw new ConflictException("already_purchased", "Bạn đã mua khóa này");
            }
            var discount = discount(command, price);
            var pending = orders.findPending(userId, courseId);
            pending.ifPresent(old -> old.expireIfDue(clock));
            if (pending.isPresent() && pending.get().status() == OrderStatus.PENDING) {
                var old = pending.get();
                if (discount.map(DiscountPolicy.Discount::code).equals(Optional.ofNullable(old.couponCode()))) {
                    return resume(old);
                }
                old.expire();
            }
            pending.ifPresent(orders::save);
            long off = discount.map(d -> Math.min(d.amountVnd(), price)).orElse(0L);
            var order = Order.create(userId, courseId, price, off, discount.map(DiscountPolicy.Discount::code).orElse(null),
                    gateway.name(), clock);
            if (order.status() == OrderStatus.PAID) {
                orders.add(order);
                publisher.publish(List.of(new PaymentSucceeded(UUID.randomUUID(), clock.instant(), order.id(),
                        userId, courseId, 0, order.couponCode())));
                return new Result(OrderViews.of(order, courses, clock), null);
            }
            var session = gateway.createSession(order);
            order.attachSession(session.gatewayRef());
            orders.add(order);
            return new Result(OrderViews.of(order, courses, clock), session.checkoutUrl());
        });
    }

    private Optional<DiscountPolicy.Discount> discount(Command command, long price) {
        if (command.couponCode() == null || command.couponCode().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(discounts.discountFor(command.couponCode().trim(), command.userId(), command.courseId(), price)
                .orElseThrow(() -> new DomainException("invalid_coupon", "Mã giảm giá không hợp lệ")));
    }

    /** Gọi lại khi còn đơn PENDING: trả đơn cũ với phiên thanh toán mới. */
    private Result resume(Order order) {
        var session = gateway.createSession(order);
        order.attachSession(session.gatewayRef());
        orders.save(order);
        return new Result(OrderViews.of(order, courses, clock), session.checkoutUrl());
    }
}
