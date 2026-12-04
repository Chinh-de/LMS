package com.lms.it.learning;

import com.lms.TestcontainersConfiguration;
import com.lms.application.event.payment.PaymentSucceeded;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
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
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class PaidEnrollmentIT {

    @Autowired WebApplicationContext context;
    @Autowired EventPublisher publisher;
    @Autowired UnitOfWork unitOfWork;
    @Autowired JdbcTemplate jdbc;

    @Test
    void aSuccessfulPaymentEnrollsTheStudentOnce() throws Exception {
        var api = new ApiTestClient(context);
        var course = CourseFixture.published(api, api.newInstructor(), 1);
        var student = api.newStudent();
        var me = api.get("/api/v1/auth/me", student.token());
        var event = new PaymentSucceeded(UUID.randomUUID(), Instant.now(), UUID.randomUUID(),
                UUID.fromString(ApiTestClient.read(me, "$.id")), UUID.fromString(course.courseId()), 100_000, null);

        // Lần giao thứ hai chỉ phát khi lần đầu đã xong: Modulith nhận diện publication theo nội dung event
        publishAndWait(event);
        publishAndWait(event);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                api.get("/api/v1/enrollments", student.token())
                        .andExpect(jsonPath("$.total").value(1))
                        .andExpect(jsonPath("$.items[0].courseId").value(course.courseId())));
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
