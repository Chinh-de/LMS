package com.lms.application.usecase.payment;

import com.lms.application.api.course.CourseRole;
import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.payment.CoursePurchases;
import com.lms.application.api.payment.DiscountPolicy;
import com.lms.application.event.payment.PaymentSucceeded;
import com.lms.application.port.payment.CoursePriceRepository;
import com.lms.application.port.payment.OrderRepository;
import com.lms.application.port.payment.PaymentGateway;
import com.lms.application.query.payment.CoursePurchasesQuery;
import com.lms.application.query.payment.GetCoursePriceQuery;
import com.lms.application.query.payment.GetOrderQuery;
import com.lms.application.query.payment.ListMyOrdersQuery;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.domain.payment.Order;
import com.lms.domain.payment.OrderStatus;
import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.IntegrationEvent;
import com.lms.kernel.NotFoundException;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentUseCaseTest {

    private static final class InMemoryOrders implements OrderRepository {
        final Map<UUID, Order> byId = new HashMap<>();

        public Optional<Order> findById(UUID id) {
            return Optional.ofNullable(byId.get(id));
        }

        public Optional<Order> findPending(UUID userId, UUID courseId) {
            return byId.values().stream().filter(o -> o.userId().equals(userId)
                    && o.courseId().equals(courseId) && o.status() == OrderStatus.PENDING).findFirst();
        }

        public boolean existsPaid(UUID userId, UUID courseId) {
            return byId.values().stream().anyMatch(o -> o.userId().equals(userId)
                    && o.courseId().equals(courseId) && o.status() == OrderStatus.PAID);
        }

        public void add(Order order) {
            byId.put(order.id(), order);
        }

        public void save(Order order) {
            byId.put(order.id(), order);
        }

        public PageResult<Order> findByUser(UUID userId, PageQuery page) {
            var mine = byId.values().stream().filter(o -> o.userId().equals(userId))
                    .sorted((a, b) -> b.createdAt().compareTo(a.createdAt())).toList();
            return new PageResult<>(mine, page.page(), page.size(), mine.size());
        }
    }

    /** Đồng hồ chỉnh tay được để thử hạn 30 phút. */
    private static final class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-07T08:00:00Z");

        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        public Instant instant() {
            return now;
        }
    }

    private final UUID course = UUID.randomUUID();
    private final UUID student = UUID.randomUUID();
    private final UUID teacher = UUID.randomUUID();

    private final MutableClock clock = new MutableClock();
    private final InMemoryOrders orders = new InMemoryOrders();
    private final Map<UUID, Long> priceOf = new HashMap<>();
    private final List<IntegrationEvent> published = new ArrayList<>();
    private boolean mayEnroll = true;
    private boolean coursePublished = true;
    private String gatewayName = "fake";
    private final Map<String, Long> coupons = new HashMap<>();

    private final CoursePriceRepository prices = new CoursePriceRepository() {
        public OptionalLong amountOf(UUID courseId) {
            return priceOf.containsKey(courseId) ? OptionalLong.of(priceOf.get(courseId)) : OptionalLong.empty();
        }

        public void save(UUID courseId, long amountVnd, Instant now) {
            priceOf.put(courseId, amountVnd);
        }
    };
    private final CourseSummaryQuery courses = ids -> ids.stream()
            .filter(course::equals)
            .map(id -> new CourseSummaryQuery.CourseSummary(id, "Java cơ bản", coursePublished)).toList();
    private final DiscountPolicy discounts = (code, userId, courseId, price) -> coupons.containsKey(code)
            ? Optional.of(new DiscountPolicy.Discount(code, coupons.get(code))) : Optional.empty();
    private final UnitOfWork unitOfWork = new UnitOfWork() {
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };
    private final EventPublisher publisher = published::addAll;
    private final PaymentGateway gateway = new PaymentGateway() {
        public String name() {
            return gatewayName;
        }

        public Session createSession(Order order) {
            return new Session("ref-" + order.id(), "http://web/checkout/" + order.courseId() + "?orderId=" + order.id());
        }

        /** Thân thư: eventId|orderId|success|amount; chữ ký hợp lệ khi header x-signature là "valid". */
        public Notification parse(String body, Map<String, String> headers) {
            if (!"valid".equals(headers.get("x-signature"))) {
                throw new InvalidSignatureException();
            }
            var p = body.split("[|]");
            return new Notification(p[0], UUID.fromString(p[1]), Boolean.parseBoolean(p[2]), Long.parseLong(p[3]));
        }

        public SignedWebhook sign(Notification n) {
            return new SignedWebhook(n.eventId() + "|" + n.orderId() + "|" + n.success() + "|" + n.amountVnd(),
                    Map.of("x-signature", "valid"));
        }
    };

    private final SetCoursePriceUseCase setPrice = new SetCoursePriceUseCase(
            (userId, courseId) -> userId.equals(teacher) ? Optional.of(CourseRole.INSTRUCTOR)
                    : userId.equals(student) ? Optional.empty() : Optional.of(CourseRole.ASSISTANT),
            prices, clock);
    private final CreateOrderUseCase create = new CreateOrderUseCase((userId, permission) -> mayEnroll, courses,
            prices, orders, discounts, gateway, unitOfWork, publisher, clock);
    private final ProcessPaymentWebhookUseCase webhook =
            new ProcessPaymentWebhookUseCase(gateway, orders, unitOfWork, publisher, clock);
    private final SimulatePaymentUseCase simulate =
            new SimulatePaymentUseCase(gateway, orders, webhook, courses, clock);
    private final CoursePurchases purchases = new CoursePurchasesQuery(prices, orders);
    private final GetCoursePriceQuery getPrice = new GetCoursePriceQuery(prices);
    private final GetOrderQuery getOrder = new GetOrderQuery(orders, courses, clock);
    private final ListMyOrdersQuery listOrders = new ListMyOrdersQuery(orders, courses, clock);

    private CreateOrder.Result buy(String coupon) {
        return create.execute(new CreateOrder.Command(student, course, coupon));
    }

    // Luật 1

    @Test
    void rule1_instructorSetsPriceAndZeroMeansFree() {
        assertThat(setPrice.execute(new SetCoursePrice.Command(teacher, course, 10_000))).isEqualTo(10_000);
        assertThat(getPrice.execute(course)).isEqualTo(10_000);
        setPrice.execute(new SetCoursePrice.Command(teacher, course, 0));
        assertThat(getPrice.execute(course)).isZero();
        assertThat(getPrice.execute(UUID.randomUUID())).isZero();
    }

    @Test
    void rule1_onlyInstructorMaySetPrice() {
        assertThatThrownBy(() -> setPrice.execute(new SetCoursePrice.Command(UUID.randomUUID(), course, 50_000)))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> setPrice.execute(new SetCoursePrice.Command(student, course, 50_000)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void rule1_rejectsNegativeAndBelowTenThousand() {
        for (long bad : new long[] {-1, 1, 9_999}) {
            assertThatThrownBy(() -> setPrice.execute(new SetCoursePrice.Command(teacher, course, bad)))
                    .isInstanceOf(DomainException.class).extracting("code").isEqualTo("invalid_price");
        }
        assertThat(priceOf).isEmpty();
    }

    // Luật 2

    @Test
    void rule2_createsPendingOrderWithCheckoutUrl() {
        priceOf.put(course, 100_000L);
        var result = buy(null);
        assertThat(result.order().status()).isEqualTo("PENDING");
        assertThat(result.order().amountVnd()).isEqualTo(100_000);
        assertThat(result.order().courseTitle()).isEqualTo("Java cơ bản");
        assertThat(result.checkoutUrl()).contains("orderId=" + result.order().id());
        assertThat(published).isEmpty();
    }

    @Test
    void rule2_requiresEnrollPermission() {
        priceOf.put(course, 100_000L);
        mayEnroll = false;
        assertThatThrownBy(() -> buy(null)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void rule2_rejectsUnpublishedUnknownFreeAndAlreadyPaidCourse() {
        priceOf.put(course, 100_000L);
        coursePublished = false;
        assertThatThrownBy(() -> buy(null)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> create.execute(new CreateOrder.Command(student, UUID.randomUUID(), null)))
                .isInstanceOf(NotFoundException.class);
        coursePublished = true;
        priceOf.put(course, 0L);
        assertThatThrownBy(() -> buy(null)).extracting("code").isEqualTo("course_free");
        priceOf.put(course, 100_000L);
        var paid = buy(null).order().id();
        orders.byId.get(paid).markPaid(clock);
        assertThatThrownBy(() -> buy(null)).extracting("code").isEqualTo("already_purchased");
    }

    // Luật 3

    @Test
    void rule3_callingAgainReturnsTheSamePendingOrder() {
        priceOf.put(course, 100_000L);
        var first = buy(null);
        var second = buy(null);
        assertThat(second.order().id()).isEqualTo(first.order().id());
        assertThat(orders.byId).hasSize(1);
    }

    @Test
    void rule3_changingCouponExpiresTheOldOrderAndCreatesANewOne() {
        priceOf.put(course, 100_000L);
        coupons.put("GIAM10", 10_000L);
        var first = buy(null);
        var second = buy("GIAM10");
        assertThat(second.order().id()).isNotEqualTo(first.order().id());
        assertThat(orders.byId.get(first.order().id()).status()).isEqualTo(OrderStatus.EXPIRED);
        assertThat(second.order().amountVnd()).isEqualTo(90_000);
    }

    // Luật 4: hết hạn tính theo Clock

    @Test
    void rule4_orderOlderThan30MinutesReadsAsExpiredAndIsReplacedOnCreate() {
        priceOf.put(course, 100_000L);
        var first = buy(null);
        clock.now = clock.now.plus(Duration.ofMinutes(30));
        assertThat(getOrder.execute(student, first.order().id()).status()).isEqualTo("EXPIRED");
        var second = buy(null);
        assertThat(second.order().id()).isNotEqualTo(first.order().id());
        assertThat(second.order().status()).isEqualTo("PENDING");
        assertThat(orders.byId.get(first.order().id()).status()).isEqualTo(OrderStatus.EXPIRED);
    }

    @Test
    void rule4_ownerOnlyReadsOrderAndListsNewestFirst() {
        priceOf.put(course, 100_000L);
        var first = buy(null);
        assertThatThrownBy(() -> getOrder.execute(UUID.randomUUID(), first.order().id()))
                .isInstanceOf(NotFoundException.class);
        clock.now = clock.now.plus(Duration.ofMinutes(31));
        var second = buy(null);
        var page = listOrders.execute(student, new PageQuery(0, 10));
        assertThat(page.items()).extracting(OrderView::id).containsExactly(second.order().id(), first.order().id());
        assertThat(page.items().get(1).status()).isEqualTo("EXPIRED");
    }

    // Luật 5

    @Test
    void rule5_amountIsPriceMinusDiscountComputedOnServer() {
        priceOf.put(course, 100_000L);
        coupons.put("GIAM30", 30_000L);
        var order = buy("GIAM30").order();
        assertThat(order.priceVnd()).isEqualTo(100_000);
        assertThat(order.discountVnd()).isEqualTo(30_000);
        assertThat(order.amountVnd()).isEqualTo(70_000);
        assertThat(order.couponCode()).isEqualTo("GIAM30");
    }

    @Test
    void rule5_invalidCouponRejectsOrder() {
        priceOf.put(course, 100_000L);
        assertThatThrownBy(() -> buy("SAI")).extracting("code").isEqualTo("invalid_coupon");
        assertThat(orders.byId).isEmpty();
    }

    @Test
    void rule5_fullDiscountIsPaidAtOnceAndStillPublishesPaymentSucceededWithZero() {
        priceOf.put(course, 100_000L);
        coupons.put("FREE", 100_000L);
        var result = buy("FREE");
        assertThat(result.order().status()).isEqualTo("PAID");
        assertThat(result.checkoutUrl()).isNull();
        assertThat(published).singleElement().isInstanceOfSatisfying(PaymentSucceeded.class, event -> {
            assertThat(event.amountVnd()).isZero();
            assertThat(event.orderId()).isEqualTo(result.order().id());
            assertThat(event.userId()).isEqualTo(student);
            assertThat(event.courseId()).isEqualTo(course);
            assertThat(event.couponCode()).isEqualTo("FREE");
        });
        assertThat(purchases.hasPaid(student, course)).isTrue();
    }

    @Test
    void coursePurchasesRequiresPaymentOnlyWhenPriced() {
        assertThat(purchases.requiresPayment(course)).isFalse();
        priceOf.put(course, 100_000L);
        assertThat(purchases.requiresPayment(course)).isTrue();
        assertThat(purchases.hasPaid(student, course)).isFalse();
    }

    // Webhook: luật 4 và 6

    private UUID pendingOrder() {
        priceOf.put(course, 100_000L);
        return buy(null).order().id();
    }

    private void send(String eventId, UUID orderId, boolean success, long amount) {
        var signed = gateway.sign(new PaymentGateway.Notification(eventId, orderId, success, amount));
        webhook.execute(new ProcessPaymentWebhook.Command("fake", signed.body(), signed.headers()));
    }

    @Test
    void rule6_validWebhookMarksPaidAndPublishesPaymentSucceeded() {
        var id = pendingOrder();
        send("e1", id, true, 100_000);
        assertThat(orders.byId.get(id).status()).isEqualTo(OrderStatus.PAID);
        assertThat(orders.byId.get(id).paidAt()).isEqualTo(clock.now);
        assertThat(published).singleElement().isInstanceOfSatisfying(PaymentSucceeded.class, event -> {
            assertThat(event.orderId()).isEqualTo(id);
            assertThat(event.amountVnd()).isEqualTo(100_000);
        });
        assertThat(purchases.hasPaid(student, course)).isTrue();
    }

    @Test
    void rule6_badSignatureIsRejectedAndChangesNothing() {
        var id = pendingOrder();
        var body = "e1|" + id + "|true|100000";
        assertThatThrownBy(() -> webhook.execute(new ProcessPaymentWebhook.Command("fake", body, Map.of())))
                .isInstanceOf(PaymentGateway.InvalidSignatureException.class);
        assertThat(orders.byId.get(id).status()).isEqualTo(OrderStatus.PENDING);
        assertThat(published).isEmpty();
    }

    @Test
    void rule6_repeatedWebhookRecordsOnceAndPublishesOnce() {
        var id = pendingOrder();
        send("e1", id, true, 100_000);
        send("e1", id, true, 100_000);
        send("e2", id, true, 100_000);
        assertThat(published).hasSize(1);
    }

    @Test
    void rule6_wrongAmountDoesNotMarkPaid() {
        var id = pendingOrder();
        send("e1", id, true, 99_999);
        assertThat(orders.byId.get(id).status()).isEqualTo(OrderStatus.PENDING);
        assertThat(published).isEmpty();
    }

    @Test
    void rule6_unknownOrderIsIgnored() {
        send("e1", UUID.randomUUID(), true, 100_000);
        assertThat(published).isEmpty();
    }

    @Test
    void rule4_successWebhookForExpiredOrderStillMarksPaid() {
        var id = pendingOrder();
        clock.now = clock.now.plus(Duration.ofMinutes(45));
        send("e1", id, true, 100_000);
        assertThat(orders.byId.get(id).status()).isEqualTo(OrderStatus.PAID);
        assertThat(published).hasSize(1);
    }

    @Test
    void rule4_failureWebhookMarksPendingOrderFailedWithoutEvent() {
        var id = pendingOrder();
        send("e1", id, false, 100_000);
        assertThat(orders.byId.get(id).status()).isEqualTo(OrderStatus.FAILED);
        assertThat(published).isEmpty();
        send("e2", id, true, 100_000);
        assertThat(orders.byId.get(id).status()).isEqualTo(OrderStatus.FAILED);
    }

    @Test
    void rule4_failureWebhookDoesNotUndoPaidOrder() {
        var id = pendingOrder();
        send("e1", id, true, 100_000);
        send("e2", id, false, 100_000);
        assertThat(orders.byId.get(id).status()).isEqualTo(OrderStatus.PAID);
    }

    // SimulatePayment

    @Test
    void simulate_goesThroughWebhookAndMarksPaid() {
        var id = pendingOrder();
        var view = simulate.execute(new SimulatePayment.Command(student, id, true));
        assertThat(view.status()).isEqualTo("PAID");
        assertThat(published).hasSize(1);
    }

    @Test
    void simulate_failureMarksFailed() {
        var id = pendingOrder();
        assertThat(simulate.execute(new SimulatePayment.Command(student, id, false)).status()).isEqualTo("FAILED");
    }

    @Test
    void simulate_onlyOwnerMaySimulate() {
        var id = pendingOrder();
        assertThatThrownBy(() -> simulate.execute(new SimulatePayment.Command(UUID.randomUUID(), id, true)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void simulate_refusedWhenGatewayIsNotFake() {
        var id = pendingOrder();
        gatewayName = "stripe";
        assertThatThrownBy(() -> simulate.execute(new SimulatePayment.Command(student, id, true)))
                .isInstanceOf(DomainException.class).extracting("code").isEqualTo("fake_gateway_only");
        assertThat(orders.byId.get(id).status()).isEqualTo(OrderStatus.PENDING);
    }
}
