package com.lms.it.payment;

import com.lms.TestcontainersConfiguration;
import com.lms.application.port.payment.CoursePriceRepository;
import com.lms.application.port.payment.OrderRepository;
import com.lms.domain.payment.Order;
import com.lms.domain.payment.OrderStatus;
import com.lms.kernel.ConflictException;
import com.lms.kernel.PageQuery;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class PaymentPersistenceIT {

    @Autowired WebApplicationContext context;
    @Autowired OrderRepository orders;
    @Autowired CoursePriceRepository prices;

    private Order order(UUID userId, UUID courseId, OrderStatus status, Instant createdAt) {
        return Order.restore(UUID.randomUUID(), userId, courseId, 199_000, 50_000, 149_000, "SALE50", status,
                "fake", "fake_ref", createdAt, null, 0);
    }

    @Test
    void coursePriceIsEmptyUntilSetThenOverwritten() throws Exception {
        var api = new ApiTestClient(context);
        var course = UUID.fromString(CourseFixture.published(api, api.newInstructor(), 1).courseId());
        var now = Instant.now().truncatedTo(ChronoUnit.MILLIS);

        assertThat(prices.amountOf(course)).isEmpty();
        prices.save(course, 199_000, now);
        assertThat(prices.amountOf(course)).hasValue(199_000);
        prices.save(course, 0, now.plusSeconds(1));
        assertThat(prices.amountOf(course)).hasValue(0);
    }

    @Test
    void orderRoundTripsAndOnlyOnePendingPerUserAndCourse() throws Exception {
        var api = new ApiTestClient(context);
        var course = UUID.fromString(CourseFixture.published(api, api.newInstructor(), 1).courseId());
        var student = api.newStudent().id();
        var first = order(student, course, OrderStatus.PENDING, Instant.now().truncatedTo(ChronoUnit.MILLIS));

        orders.add(first);

        var loaded = orders.findById(first.id()).orElseThrow();
        assertThat(loaded.amountVnd()).isEqualTo(149_000);
        assertThat(loaded.discountVnd()).isEqualTo(50_000);
        assertThat(loaded.couponCode()).isEqualTo("SALE50");
        assertThat(loaded.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(orders.findPending(student, course)).isPresent();
        assertThat(orders.existsPaid(student, course)).isFalse();

        // Đơn PENDING thứ hai cùng người, cùng khóa
        assertThatThrownBy(() -> orders.add(order(student, course, OrderStatus.PENDING, Instant.now())))
                .isInstanceOf(ConflictException.class);
        // Id trùng
        assertThatThrownBy(() -> orders.add(first)).isInstanceOf(ConflictException.class);
        // Đơn đã chốt thì không cản đơn PENDING mới
        orders.add(order(student, course, OrderStatus.FAILED, Instant.now()));
    }

    @Test
    void saveUsesTheVersionToRejectStaleWrites() throws Exception {
        var api = new ApiTestClient(context);
        var course = UUID.fromString(CourseFixture.published(api, api.newInstructor(), 1).courseId());
        var student = api.newStudent().id();
        var created = order(student, course, OrderStatus.PENDING, Instant.now());
        orders.add(created);

        var fresh = orders.findById(created.id()).orElseThrow();
        var paid = Order.restore(fresh.id(), fresh.userId(), fresh.courseId(), fresh.priceVnd(), fresh.discountVnd(),
                fresh.amountVnd(), fresh.couponCode(), OrderStatus.PAID, fresh.gateway(), fresh.gatewayRef(),
                fresh.createdAt(), Instant.now(), fresh.version());
        orders.save(paid);

        assertThat(orders.existsPaid(student, course)).isTrue();
        assertThat(orders.findPending(student, course)).isEmpty();
        // Bản đọc trước đó đã cũ
        assertThatThrownBy(() -> orders.save(paid)).isInstanceOf(OptimisticLockingFailureException.class);
    }

    @Test
    void listsNewestFirstWithPaging() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var student = api.newStudent().id();
        var base = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        var ids = new java.util.ArrayList<UUID>();
        for (int i = 0; i < 3; i++) {
            var course = UUID.fromString(CourseFixture.published(api, teacher, 1).courseId());
            var created = order(student, course, OrderStatus.PENDING, base.plusSeconds(i));
            orders.add(created);
            ids.add(created.id());
        }

        var page = orders.findByUser(student, new PageQuery(0, 2));

        assertThat(page.total()).isEqualTo(3);
        assertThat(page.items()).extracting(Order::id).containsExactly(ids.get(2), ids.get(1));
        assertThat(orders.findByUser(student, new PageQuery(1, 2)).items()).extracting(Order::id)
                .containsExactly(ids.get(0));
    }
}
