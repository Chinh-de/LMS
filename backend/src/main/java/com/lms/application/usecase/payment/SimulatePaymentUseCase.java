package com.lms.application.usecase.payment;

import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.port.payment.OrderRepository;
import com.lms.application.port.payment.PaymentGateway;
import com.lms.kernel.DomainException;
import com.lms.kernel.NotFoundException;

import java.time.Clock;

public class SimulatePaymentUseCase implements SimulatePayment {

    private final PaymentGateway gateway;
    private final OrderRepository orders;
    private final ProcessPaymentWebhook webhook;
    private final CourseSummaryQuery courses;
    private final Clock clock;

    public SimulatePaymentUseCase(PaymentGateway gateway, OrderRepository orders, ProcessPaymentWebhook webhook,
                                  CourseSummaryQuery courses, Clock clock) {
        this.gateway = gateway;
        this.orders = orders;
        this.webhook = webhook;
        this.courses = courses;
        this.clock = clock;
    }

    @Override
    public OrderView execute(Command command) {
        var order = orders.findById(command.orderId()).filter(o -> o.userId().equals(command.userId()))
                .orElseThrow(() -> new NotFoundException("order_not_found", "Không tìm thấy đơn"));
        if (!"fake".equals(gateway.name())) {
            throw new DomainException("fake_gateway_only", "Chỉ cổng giả lập mới giả lập thanh toán");
        }
        var signed = gateway.sign(new PaymentGateway.Notification("fake-" + order.id() + "-" + command.success(),
                order.id(), command.success(), order.amountVnd()));
        webhook.execute(new ProcessPaymentWebhook.Command(gateway.name(), signed.body(), signed.headers()));
        return OrderViews.of(orders.findById(order.id()).orElseThrow(), courses, clock);
    }
}
