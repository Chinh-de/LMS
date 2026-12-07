package com.lms.application.usecase.payment;

import com.lms.application.event.payment.PaymentSucceeded;
import com.lms.application.port.payment.OrderRepository;
import com.lms.application.port.payment.PaymentGateway;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.kernel.NotFoundException;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class ProcessPaymentWebhookUseCase implements ProcessPaymentWebhook {

    private final PaymentGateway gateway;
    private final OrderRepository orders;
    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public ProcessPaymentWebhookUseCase(PaymentGateway gateway, OrderRepository orders, UnitOfWork unitOfWork,
                                        EventPublisher publisher, Clock clock) {
        this.gateway = gateway;
        this.orders = orders;
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Override
    public void execute(Command command) {
        if (!gateway.name().equals(command.gateway())) {
            throw new NotFoundException("gateway_not_found", "Không có cổng thanh toán này");
        }
        var notification = gateway.parse(command.body(), command.headers());
        unitOfWork.execute(() -> {
            // Đơn lạ hoặc sai số tiền: bỏ qua êm để cổng không gửi lại mãi
            var order = orders.findById(notification.orderId())
                    .filter(o -> o.amountVnd() == notification.amountVnd()).orElse(null);
            if (order == null) {
                return null;
            }
            order.expireIfDue(clock);
            if (!notification.success()) {
                order.markFailed();
                orders.save(order);
            } else if (order.markPaid(clock)) {
                orders.save(order);
                publisher.publish(List.of(new PaymentSucceeded(UUID.randomUUID(), clock.instant(), order.id(),
                        order.userId(), order.courseId(), order.amountVnd(), order.couponCode())));
            }
            return null;
        });
    }
}
