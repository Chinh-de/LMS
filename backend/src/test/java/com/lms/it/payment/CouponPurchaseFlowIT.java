package com.lms.it.payment;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.context.WebApplicationContext;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Luồng mua khóa có mã giảm giá qua REST thật, đi xuyên ba nghiệp vụ: promotion (mã), payment (đơn, cổng giả),
 * learning (ghi danh). Cấu hình giống {@link PaymentFlowIT} để dùng lại cùng một Spring context.
 */
@SpringBootTest(properties = {"lms.payment.gateway=fake", "lms.payment.webhook-secret=flow-it-secret"})
@ActiveProfiles("demo")
@Import(TestcontainersConfiguration.class)
class CouponPurchaseFlowIT {

    private static final long PRICE = 200_000;

    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;

    private record Coupon(String id, String code) {}

    private String pricedCourse(ApiTestClient api) throws Exception {
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        api.put("/api/v1/courses/" + course.courseId() + "/price", teacher.token(), "{\"amountVnd\":" + PRICE + "}")
                .andExpect(status().isOk());
        return course.courseId();
    }

    /** Mã áp cho mọi khóa, còn hạn, tạo qua REST bởi một quản trị viên có PROMOTION_MANAGE. */
    private Coupon newCoupon(ApiTestClient api, String type, long value) throws Exception {
        var code = "FLOW" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
        var now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        var created = api.post("/api/v1/coupons", api.newAdmin().token(),
                        "{\"code\":\"" + code + "\",\"type\":\"" + type + "\",\"value\":" + value
                                + ",\"startsAt\":\"" + now.minus(1, ChronoUnit.DAYS) + "\""
                                + ",\"endsAt\":\"" + now.plus(30, ChronoUnit.DAYS) + "\"}")
                .andExpect(status().isCreated());
        return new Coupon(ApiTestClient.read(created, "$.id"), code);
    }

    private static String orderBody(String courseId, String couponCode) {
        return "{\"courseId\":\"" + courseId + "\""
                + (couponCode == null ? "" : ",\"couponCode\":\"" + couponCode + "\"") + "}";
    }

    private String createOrder(ApiTestClient api, ApiTestClient.TestUser student, String courseId, String couponCode)
            throws Exception {
        var created = api.post("/api/v1/orders", student.token(), orderBody(courseId, couponCode))
                .andExpect(status().isCreated());
        return ApiTestClient.read(created, "$.order.id");
    }

    private void awaitEnrolled(ApiTestClient api, ApiTestClient.TestUser student, String courseId) {
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> api.get("/api/v1/enrollments", student.token())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.courseId=='" + courseId + "')]").isNotEmpty()));
    }

    private void awaitRedemptions(Coupon coupon, int expected) {
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(jdbc.queryForObject(
                "select count(*) from redemptions where coupon_id = ?::uuid", Integer.class, coupon.id()))
                .isEqualTo(expected));
    }

    @Test
    void couponLowersTheOrderThenPaymentEnrollsAndRecordsOneUse() throws Exception {
        var api = new ApiTestClient(context);
        var courseId = pricedCourse(api);
        var coupon = newCoupon(api, "AMOUNT", 50_000);
        var student = api.newStudent();

        var created = api.post("/api/v1/orders", student.token(), orderBody(courseId, coupon.code()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.order.status").value("PENDING"))
                .andExpect(jsonPath("$.order.priceVnd").value(PRICE))
                .andExpect(jsonPath("$.order.discountVnd").value(50_000))
                .andExpect(jsonPath("$.order.amountVnd").value(PRICE - 50_000))
                .andExpect(jsonPath("$.order.couponCode").value(coupon.code()));
        String orderId = ApiTestClient.read(created, "$.order.id");

        api.post("/api/v1/payments/fake/" + orderId, student.token(), "{\"success\":true}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));

        awaitEnrolled(api, student, courseId);
        awaitRedemptions(coupon, 1);
        api.get("/api/v1/coupons?page=0&size=100", api.newAdmin().token())
                .andExpect(jsonPath("$.items[?(@.id=='" + coupon.id() + "')].used").value(hasItem(1)));
    }

    @Test
    void aFullDiscountPaysImmediatelyEnrollsAndRecordsTheUse() throws Exception {
        var api = new ApiTestClient(context);
        var courseId = pricedCourse(api);
        var coupon = newCoupon(api, "PERCENT", 100);
        var student = api.newStudent();

        api.post("/api/v1/orders", student.token(), orderBody(courseId, coupon.code()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.order.status").value("PAID"))
                .andExpect(jsonPath("$.order.amountVnd").value(0))
                .andExpect(jsonPath("$.checkoutUrl").doesNotExist());

        awaitEnrolled(api, student, courseId);
        awaitRedemptions(coupon, 1);
    }

    @Test
    void anUnknownCouponIsRejectedAndNoOrderIsCreated() throws Exception {
        var api = new ApiTestClient(context);
        var courseId = pricedCourse(api);
        var student = api.newStudent();

        api.post("/api/v1/orders", student.token(), orderBody(courseId, "KHONGCO123"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("invalid_coupon"));

        api.get("/api/v1/orders/mine", student.token()).andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    void changingTheCouponExpiresThePendingOrder() throws Exception {
        var api = new ApiTestClient(context);
        var courseId = pricedCourse(api);
        var coupon = newCoupon(api, "PERCENT", 10);
        var student = api.newStudent();
        var first = createOrder(api, student, courseId, null);

        var second = createOrder(api, student, courseId, coupon.code());

        assertThat(second).isNotEqualTo(first);
        api.get("/api/v1/orders/" + first, student.token()).andExpect(jsonPath("$.status").value("EXPIRED"));
        api.get("/api/v1/orders/" + second, student.token())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.discountVnd").value(PRICE / 10));
    }

    @Test
    void aFailedPaymentDoesNotConsumeTheCoupon() throws Exception {
        var api = new ApiTestClient(context);
        var courseId = pricedCourse(api);
        var coupon = newCoupon(api, "AMOUNT", 50_000);
        var student = api.newStudent();
        var orderId = createOrder(api, student, courseId, coupon.code());

        api.post("/api/v1/payments/fake/" + orderId, student.token(), "{\"success\":false}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FAILED"));

        awaitRedemptions(coupon, 0);
        // Mã còn dùng được cho đơn mới của cùng học viên
        api.post("/api/v1/orders", student.token(), orderBody(courseId, coupon.code()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.order.discountVnd").value(50_000));
    }

    @Test
    void eachUserUsesACouponOnlyOnce() throws Exception {
        var api = new ApiTestClient(context);
        var first = pricedCourse(api);
        var second = pricedCourse(api);
        var coupon = newCoupon(api, "AMOUNT", 50_000);
        var student = api.newStudent();
        var orderId = createOrder(api, student, first, coupon.code());
        api.post("/api/v1/payments/fake/" + orderId, student.token(), "{\"success\":true}").andExpect(status().isOk());
        // Lượt dùng ghi bất đồng bộ qua event: chờ ghi xong rồi mới thử dùng lại
        awaitRedemptions(coupon, 1);

        api.post("/api/v1/orders", student.token(), orderBody(second, coupon.code()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("invalid_coupon"));
        // Học viên khác vẫn dùng được
        api.post("/api/v1/orders", api.newStudent().token(), orderBody(second, coupon.code()))
                .andExpect(status().isCreated());
    }
}
