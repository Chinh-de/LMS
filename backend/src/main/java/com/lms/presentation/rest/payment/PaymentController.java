package com.lms.presentation.rest.payment;

import com.lms.application.api.identity.CurrentUserProvider;
import com.lms.application.query.payment.GetCoursePrice;
import com.lms.application.query.payment.GetOrder;
import com.lms.application.query.payment.ListMyOrders;
import com.lms.application.usecase.payment.CreateOrder;
import com.lms.application.usecase.payment.OrderView;
import com.lms.application.usecase.payment.SetCoursePrice;
import com.lms.application.usecase.payment.SimulatePayment;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Giá khóa, đơn hàng và thanh toán giả lập. */
@RestController
@RequestMapping("/api/v1")
class PaymentController {

    record PriceRequest(@NotNull Long amountVnd) {}

    record PriceResponse(long amountVnd) {}

    record OrderRequest(@NotNull UUID courseId, String couponCode) {}

    record CheckoutResponse(OrderView order, String checkoutUrl) {}

    record SimulationRequest(@NotNull Boolean success) {}

    private final GetCoursePrice getPrice;
    private final SetCoursePrice setPrice;
    private final CreateOrder createOrder;
    private final GetOrder getOrder;
    private final ListMyOrders listMyOrders;
    private final SimulatePayment simulatePayment;
    private final CurrentUserProvider currentUser;

    PaymentController(GetCoursePrice getPrice, SetCoursePrice setPrice, CreateOrder createOrder,
                      GetOrder getOrder, ListMyOrders listMyOrders, SimulatePayment simulatePayment,
                      CurrentUserProvider currentUser) {
        this.getPrice = getPrice;
        this.setPrice = setPrice;
        this.createOrder = createOrder;
        this.getOrder = getOrder;
        this.listMyOrders = listMyOrders;
        this.simulatePayment = simulatePayment;
        this.currentUser = currentUser;
    }

    @GetMapping("/courses/{courseId}/price")
    PriceResponse price(@PathVariable UUID courseId) {
        return new PriceResponse(getPrice.execute(courseId));
    }

    @PutMapping("/courses/{courseId}/price")
    PriceResponse setPrice(@PathVariable UUID courseId, @Valid @RequestBody PriceRequest request) {
        return new PriceResponse(setPrice.execute(
                new SetCoursePrice.Command(currentUser.require().id(), courseId, request.amountVnd())));
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    CheckoutResponse create(@Valid @RequestBody OrderRequest request) {
        var result = createOrder.execute(new CreateOrder.Command(
                currentUser.require().id(), request.courseId(), request.couponCode()));
        return new CheckoutResponse(result.order(), result.checkoutUrl());
    }

    // "mine" là đường dẫn cố định nên được chọn trước "{id}"
    @GetMapping("/orders/mine")
    PageResult<OrderView> mine(@RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "10") int size) {
        return listMyOrders.execute(currentUser.require().id(), new PageQuery(page, size));
    }

    @GetMapping("/orders/{id}")
    OrderView order(@PathVariable UUID id) {
        return getOrder.execute(currentUser.require().id(), id);
    }

    @PostMapping("/payments/fake/{orderId}")
    OrderView simulate(@PathVariable UUID orderId, @Valid @RequestBody SimulationRequest request) {
        return simulatePayment.execute(
                new SimulatePayment.Command(currentUser.require().id(), orderId, request.success()));
    }
}
