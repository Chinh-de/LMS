package com.lms.it.promotion;

import com.lms.TestcontainersConfiguration;
import com.lms.application.api.payment.DiscountPolicy;
import com.lms.application.event.payment.PaymentSucceeded;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.application.usecase.promotion.ManageCoupons;
import com.lms.kernel.ConflictException;
import com.lms.kernel.PageQuery;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class PromotionIT {

    @Autowired WebApplicationContext context;
    @Autowired ManageCoupons coupons;
    @Autowired DiscountPolicy discounts;
    @Autowired EventPublisher publisher;
    @Autowired UnitOfWork unitOfWork;
    @Autowired JdbcTemplate jdbc;

    private static String newCode() {
        return "IT" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
    }

    private ManageCoupons.CreateCommand command(UUID admin, String code, Integer maxUses, UUID courseId) {
        var now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        return new ManageCoupons.CreateCommand(admin, code, "AMOUNT", 50_000,
                now.minus(Duration.ofDays(1)), now.plus(Duration.ofDays(1)), maxUses, courseId);
    }

    @Test
    void couponsAreStoredListedAndDisabled() throws Exception {
        var api = new ApiTestClient(context);
        var admin = api.newAdmin().id();
        var courseId = UUID.fromString(CourseFixture.published(api, api.newInstructor(), 1).courseId());
        var code = newCode();

        var created = coupons.create(command(admin, code.toLowerCase(Locale.ROOT), 10, courseId));

        assertThatThrownBy(() -> coupons.create(command(admin, code, null, null)))
                .isInstanceOf(ConflictException.class);
        var listed = coupons.list(admin, new PageQuery(0, 100)).items().stream()
                .filter(c -> c.id().equals(created.id())).findFirst().orElseThrow();
        assertThat(listed).isEqualTo(created);
        assertThat(listed.code()).isEqualTo(code);
        assertThat(listed.courseId()).isEqualTo(courseId);

        var disabled = coupons.disable(admin, created.id());

        assertThat(disabled.active()).isFalse();
        assertThat(discounts.discountFor(code, UUID.randomUUID(), courseId, 200_000)).isEmpty();
    }

    @Test
    void paymentDeliveredTwiceRecordsOneUse() throws Exception {
        var api = new ApiTestClient(context);
        var admin = api.newAdmin().id();
        var code = newCode();
        var created = coupons.create(command(admin, code, null, null));
        var buyer = UUID.randomUUID();
        var courseId = UUID.randomUUID();
        assertThat(discounts.discountFor(code, buyer, courseId, 200_000))
                .contains(new DiscountPolicy.Discount(code, 50_000));
        var event = new PaymentSucceeded(UUID.randomUUID(), Instant.now(), UUID.randomUUID(), buyer, courseId,
                150_000, code);

        // Lần giao thứ hai chỉ phát khi lần đầu đã xong: Modulith nhận diện publication theo nội dung event
        publishAndWait(event);
        publishAndWait(event);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(jdbc.queryForObject(
                "select count(*) from redemptions where coupon_id = ?", Long.class, created.id())).isEqualTo(1));
        assertThat(discounts.discountFor(code, buyer, courseId, 200_000)).isEmpty();
        assertThat(discounts.discountFor(code, UUID.randomUUID(), courseId, 200_000)).isPresent();
        assertThat(coupons.list(admin, new PageQuery(0, 100)).items().stream()
                .filter(c -> c.id().equals(created.id())).findFirst().orElseThrow().used()).isEqualTo(1);
    }

    private void publishAndWait(PaymentSucceeded event) {
        unitOfWork.execute(() -> {
            publisher.publish(List.of(event));
            return null;
        });
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(jdbc.queryForObject(
                "select count(*) from event_publication where completion_date is null", Integer.class)).isZero());
    }
}
