package com.lms.presentation.rest.payment;

import com.lms.application.api.identity.CurrentUser;
import com.lms.application.port.payment.PaymentGateway;
import com.lms.application.query.payment.GetCoursePrice;
import com.lms.application.query.payment.GetOrder;
import com.lms.application.query.payment.ListMyOrders;
import com.lms.application.usecase.payment.CreateOrder;
import com.lms.application.usecase.payment.OrderView;
import com.lms.application.usecase.payment.ProcessPaymentWebhook;
import com.lms.application.usecase.payment.SetCoursePrice;
import com.lms.application.usecase.payment.SimulatePayment;
import com.lms.infrastructure.web.ApiExceptionHandler;
import com.lms.kernel.NotFoundException;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Controller payment qua MockMvc độc lập, use case là bản giả nên không cần Docker. */
class PaymentRestTest {

    private static final UUID USER = UUID.randomUUID();
    private static final UUID COURSE = UUID.randomUUID();
    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final OrderView ORDER = new OrderView(ORDER_ID, COURSE, "Java", 500_000, 50_000, 450_000,
            "SALE10", "PENDING", Instant.parse("2026-12-07T10:00:00Z"));

    private final List<Object> calls = new ArrayList<>();
    private final List<ProcessPaymentWebhook.Command> webhooks = new ArrayList<>();
    private boolean badSignature;

    private final GetCoursePrice getPrice = id -> 0;
    private final SetCoursePrice setPrice = command -> {
        calls.add(command);
        return command.amountVnd();
    };
    private final CreateOrder createOrder = command -> {
        calls.add(command);
        return new CreateOrder.Result(ORDER, "http://web/checkout/" + COURSE + "?orderId=" + ORDER_ID);
    };
    private final GetOrder getOrder = (user, id) -> {
        if (!id.equals(ORDER_ID)) {
            throw new NotFoundException("order_not_found", "Không thấy đơn");
        }
        return ORDER;
    };
    private final ListMyOrders listMyOrders = (user, page) -> {
        calls.add(page);
        return new PageResult<>(List.of(ORDER), page.page(), page.size(), 1);
    };
    private final SimulatePayment simulate = command -> {
        calls.add(command);
        return ORDER;
    };
    private final ProcessPaymentWebhook webhook = command -> {
        if (badSignature) {
            throw new PaymentGateway.InvalidSignatureException();
        }
        webhooks.add(command);
    };

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
                    new PaymentController(getPrice, setPrice, createOrder, getOrder, listMyOrders, simulate,
                            () -> new CurrentUser(USER)),
                    new PaymentWebhookController(webhook))
            .setControllerAdvice(new ApiExceptionHandler())
            .build();

    @Test
    void readsPriceWithoutLogin() throws Exception {
        mvc.perform(get("/api/v1/courses/{id}/price", COURSE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amountVnd").value(0));
    }

    @Test
    void setsPriceAsCurrentUser() throws Exception {
        mvc.perform(put("/api/v1/courses/{id}/price", COURSE).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountVnd\":199000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amountVnd").value(199000));
        assertThat(calls).containsExactly(new SetCoursePrice.Command(USER, COURSE, 199000));
    }

    @Test
    void priceNeedsAnAmount() throws Exception {
        mvc.perform(put("/api/v1/courses/{id}/price", COURSE).contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("amountVnd"));
    }

    @Test
    void createsOrderAndReturnsCheckoutUrl() throws Exception {
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":\"" + COURSE + "\",\"couponCode\":\"SALE10\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.order.id").value(ORDER_ID.toString()))
                .andExpect(jsonPath("$.order.courseTitle").value("Java"))
                .andExpect(jsonPath("$.order.priceVnd").value(500000))
                .andExpect(jsonPath("$.order.discountVnd").value(50000))
                .andExpect(jsonPath("$.order.amountVnd").value(450000))
                .andExpect(jsonPath("$.order.couponCode").value("SALE10"))
                .andExpect(jsonPath("$.order.status").value("PENDING"))
                .andExpect(jsonPath("$.order.createdAt").exists())
                .andExpect(jsonPath("$.checkoutUrl").value("http://web/checkout/" + COURSE + "?orderId=" + ORDER_ID));
        assertThat(calls).containsExactly(new CreateOrder.Command(USER, COURSE, "SALE10"));
    }

    @Test
    void orderWithoutCouponPassesNull() throws Exception {
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":\"" + COURSE + "\"}"))
                .andExpect(status().isCreated());
        assertThat(calls).containsExactly(new CreateOrder.Command(USER, COURSE, null));
    }

    @Test
    void orderNeedsACourse() throws Exception {
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("courseId"));
    }

    @Test
    void readsOneOrderAndMissingOrderIs404() throws Exception {
        mvc.perform(get("/api/v1/orders/{id}", ORDER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ORDER_ID.toString()));
        mvc.perform(get("/api/v1/orders/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void minePathIsNotTakenForAnOrderId() throws Exception {
        mvc.perform(get("/api/v1/orders/mine").param("page", "2").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(ORDER_ID.toString()))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.total").value(1));
        assertThat(calls).containsExactly(new PageQuery(2, 5));
    }

    @Test
    void simulatesPaymentForTheOrder() throws Exception {
        mvc.perform(post("/api/v1/payments/fake/{id}", ORDER_ID).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"success\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ORDER_ID.toString()));
        assertThat(calls).containsExactly(new SimulatePayment.Command(USER, ORDER_ID, false));
    }

    @Test
    void simulationNeedsSuccessFlag() throws Exception {
        mvc.perform(post("/api/v1/payments/fake/{id}", ORDER_ID).contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void webhookPassesRawBodyAndLowerCasedHeaders() throws Exception {
        var body = "{\"id\": \"evt_1\",  \"x\":1}";
        mvc.perform(post("/api/v1/payments/webhooks/fake").contentType(MediaType.APPLICATION_JSON)
                        .header("X-Lms-Signature", "abc123").content(body))
                .andExpect(status().isOk());
        assertThat(webhooks).hasSize(1);
        var command = webhooks.get(0);
        assertThat(command.gateway()).isEqualTo("fake");
        assertThat(command.body()).isEqualTo(body);
        assertThat(command.headers()).containsEntry("x-lms-signature", "abc123");
    }

    @Test
    void webhookWithBadSignatureIs400() throws Exception {
        badSignature = true;
        mvc.perform(post("/api/v1/payments/webhooks/stripe").content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_signature"));
    }
}
