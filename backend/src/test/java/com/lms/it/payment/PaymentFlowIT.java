package com.lms.it.payment;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Luồng đặt giá, mua và thanh toán qua REST thật, với cổng giả lập (profile demo). */
@SpringBootTest(properties = {"lms.payment.gateway=fake", "lms.payment.webhook-secret=flow-it-secret"})
@ActiveProfiles("demo")
@Import(TestcontainersConfiguration.class)
class PaymentFlowIT {

    private static final String SECRET = "flow-it-secret";
    private static final long PRICE = 199_000;

    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;

    /** Khóa đã xuất bản, đã đặt giá 199.000; trả về cả giảng viên và id khóa. */
    private record PricedCourse(ApiTestClient.TestUser teacher, String id) {}

    private PricedCourse pricedCourse(ApiTestClient api) throws Exception {
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        api.put("/api/v1/courses/" + course.courseId() + "/price", teacher.token(), "{\"amountVnd\":" + PRICE + "}")
                .andExpect(status().isOk());
        return new PricedCourse(teacher, course.courseId());
    }

    private String createOrder(ApiTestClient api, ApiTestClient.TestUser student, String courseId) throws Exception {
        var created = api.post("/api/v1/orders", student.token(), "{\"courseId\":\"" + courseId + "\"}")
                .andExpect(status().isCreated());
        return ApiTestClient.read(created, "$.order.id");
    }

    private void awaitEnrollments(ApiTestClient api, ApiTestClient.TestUser student, int total, String courseId) {
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            var result = api.get("/api/v1/enrollments", student.token()).andExpect(status().isOk());
            assertThat((Integer) ApiTestClient.read(result, "$.total")).isEqualTo(total);
            if (total > 0) {
                result.andExpect(jsonPath("$.items[0].courseId").value(courseId));
            }
        });
    }

    @Test
    void onlyTheInstructorSetsAValidPriceAndGuestsSeeIt() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var other = api.newInstructor();
        var student = api.newStudent();
        var course = CourseFixture.published(api, teacher, 1);
        var price = "/api/v1/courses/" + course.courseId() + "/price";

        api.get(price, null).andExpect(status().isOk()).andExpect(jsonPath("$.amountVnd").value(0));
        api.put(price, teacher.token(), "{\"amountVnd\":199000}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.amountVnd").value(199_000));
        api.get(price, null).andExpect(status().isOk()).andExpect(jsonPath("$.amountVnd").value(199_000));

        api.put(price, other.token(), "{\"amountVnd\":300000}")
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("course_manager_required"));
        api.put(price, student.token(), "{\"amountVnd\":300000}").andExpect(status().isForbidden());
        api.put(price, teacher.token(), "{\"amountVnd\":5000}")
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("invalid_price"));
        api.get(price, null).andExpect(jsonPath("$.amountVnd").value(199_000));
    }

    @Test
    void orderIsPendingResumedOnRepeatAndDirectEnrollmentNeedsPayment() throws Exception {
        var api = new ApiTestClient(context);
        var course = pricedCourse(api);
        var student = api.newStudent();

        var first = api.post("/api/v1/orders", student.token(), "{\"courseId\":\"" + course.id() + "\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.order.status").value("PENDING"))
                .andExpect(jsonPath("$.order.priceVnd").value(PRICE))
                .andExpect(jsonPath("$.order.amountVnd").value(PRICE))
                .andExpect(jsonPath("$.order.courseId").value(course.id()));
        String orderId = ApiTestClient.read(first, "$.order.id");
        assertThat((String) ApiTestClient.read(first, "$.checkoutUrl")).endsWith("/checkout/" + course.id() + "?orderId=" + orderId);

        api.post("/api/v1/orders", student.token(), "{\"courseId\":\"" + course.id() + "\"}")
                .andExpect(jsonPath("$.order.id").value(orderId))
                .andExpect(jsonPath("$.order.status").value("PENDING"));
        assertThat(jdbc.queryForObject("select count(*) from orders where user_id = ?::uuid and course_id = ?::uuid",
                Integer.class, student.id().toString(), course.id())).isEqualTo(1);

        api.post("/api/v1/courses/" + course.id() + "/enrollments", student.token(), null)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("payment_required"));
        awaitEnrollments(api, student, 0, course.id());
    }

    @Test
    void successfulPaymentMarksPaidEnrollsAndAppearsInHistory() throws Exception {
        var api = new ApiTestClient(context);
        var course = pricedCourse(api);
        var student = api.newStudent();
        var orderId = createOrder(api, student, course.id());

        api.post("/api/v1/payments/fake/" + orderId, student.token(), "{\"success\":true}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));

        api.get("/api/v1/orders/" + orderId, student.token())
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));
        awaitEnrollments(api, student, 1, course.id());
        api.get("/api/v1/orders/mine", student.token())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(orderId))
                .andExpect(jsonPath("$.items[0].status").value("PAID"));
        // Đã mua thì không tạo đơn nữa
        api.post("/api/v1/orders", student.token(), "{\"courseId\":\"" + course.id() + "\"}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("already_purchased"));
        // Người khác không xem được đơn này
        api.get("/api/v1/orders/" + orderId, api.newStudent().token()).andExpect(status().isNotFound());
    }

    @Test
    void failedPaymentMarksFailedAndDoesNotEnroll() throws Exception {
        var api = new ApiTestClient(context);
        var course = pricedCourse(api);
        var student = api.newStudent();
        var orderId = createOrder(api, student, course.id());

        api.post("/api/v1/payments/fake/" + orderId, student.token(), "{\"success\":false}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FAILED"));

        api.get("/api/v1/orders/mine", student.token())
                .andExpect(jsonPath("$.items[0].status").value("FAILED"));
        api.post("/api/v1/courses/" + course.id() + "/enrollments", student.token(), null)
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("payment_required"));
        awaitEnrollments(api, student, 0, course.id());
        // Sau khi thất bại có thể đặt đơn mới
        api.post("/api/v1/orders", student.token(), "{\"courseId\":\"" + course.id() + "\"}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.order.status").value("PENDING"));
    }

    @Test
    void webhookWithBadSignatureIsRejectedAndSignedRepeatIsRecordedOnce() throws Exception {
        var api = new ApiTestClient(context);
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var course = pricedCourse(api);
        var student = api.newStudent();
        var orderId = createOrder(api, student, course.id());
        var body = "{\"eventId\":\"evt-1\",\"orderId\":\"" + orderId + "\",\"success\":true,\"amountVnd\":" + PRICE + "}";

        send(mvc, body, "0".repeat(64)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_signature"));
        mvc.perform(post("/api/v1/payments/webhooks/fake").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        api.get("/api/v1/orders/" + orderId, student.token()).andExpect(jsonPath("$.status").value("PENDING"));

        // Ký đúng nhưng sai số tiền: không ghi PAID
        var wrongAmount = body.replace(String.valueOf(PRICE), "1000");
        send(mvc, wrongAmount, sign(wrongAmount)).andExpect(status().isOk());
        api.get("/api/v1/orders/" + orderId, student.token()).andExpect(jsonPath("$.status").value("PENDING"));

        send(mvc, body, sign(body)).andExpect(status().isOk());
        send(mvc, body, sign(body)).andExpect(status().isOk());

        api.get("/api/v1/orders/" + orderId, student.token()).andExpect(jsonPath("$.status").value("PAID"));
        awaitEnrollments(api, student, 1, course.id());
        assertThat(jdbc.queryForObject(
                "select count(distinct serialized_event) from event_publication where event_type like '%PaymentSucceeded' "
                        + "and serialized_event like ?", Integer.class, "%" + orderId + "%")).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from enrollments where student_id = ?::uuid and course_id = ?::uuid",
                Integer.class, student.id().toString(), course.id())).isEqualTo(1);
    }

    private static org.springframework.test.web.servlet.ResultActions send(MockMvc mvc, String body, String signature)
            throws Exception {
        return mvc.perform(post("/api/v1/payments/webhooks/fake").contentType(MediaType.APPLICATION_JSON)
                .header("x-lms-signature", signature).content(body));
    }

    private static String sign(String body) throws Exception {
        var mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }
}
