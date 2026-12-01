package com.lms.engagement;

import com.lms.TestcontainersConfiguration;
import com.lms.engagement.application.usecase.SendPendingEmailsUseCase;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Testcontainers
class NotificationIT {

    @Container
    static final GenericContainer<?> MAILPIT = new GenericContainer<>("axllent/mailpit:v1.27.0")
            .withExposedPorts(1025, 8025)
            // Tra DNS ngược làm lời chào SMTP chậm quá thời hạn đọc trên Docker Desktop
            .withEnv("MP_SMTP_DISABLE_RDNS", "true")
            .waitingFor(Wait.forHttp("/api/v1/messages").forPort(8025));

    @DynamicPropertySource
    static void mail(DynamicPropertyRegistry registry) {
        registry.add("spring.mail.host", MAILPIT::getHost);
        registry.add("spring.mail.port", () -> MAILPIT.getMappedPort(1025));
    }

    @Autowired WebApplicationContext context;
    @Autowired SendPendingEmailsUseCase sendPendingEmails;

    private static String mailbox(String email) throws Exception {
        var url = "http://" + MAILPIT.getHost() + ":" + MAILPIT.getMappedPort(8025)
                + "/api/v1/search?query=to:" + email;
        try (var http = HttpClient.newHttpClient()) {
            return http.send(HttpRequest.newBuilder(URI.create(url)).build(),
                    HttpResponse.BodyHandlers.ofString()).body();
        }
    }

    @Test
    void newLessonsAndAssignmentsReachStudentsInTheAppAndByEmail() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newUser(false);
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        var student = api.newUser(false);
        var outsider = api.newUser(false);
        api.post(base + "/enrollments", student.token(), null).andExpect(status().isCreated());
        String sectionId = ApiTestClient.read(api.get(base, teacher.token()), "$.sections[0].id");

        api.post(base + "/sections/" + sectionId + "/lessons", teacher.token(),
                        "{\"title\":\"Bài mới toanh\",\"type\":\"ARTICLE\",\"data\":{\"markdown\":\"x\"}}")
                .andExpect(status().isCreated());
        api.post(base + "/assignments", teacher.token(),
                        "{\"title\":\"Tiểu luận\",\"instructions\":\"x\",\"maxScore\":10,\"dueAt\":\""
                                + Instant.now().plusSeconds(3600) + "\"}")
                .andExpect(status().isCreated());

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                api.get("/api/v1/notifications", student.token())
                        .andExpect(jsonPath("$.unread").value(2))
                        .andExpect(jsonPath("$.page.total").value(2)));
        api.get("/api/v1/notifications", outsider.token()).andExpect(jsonPath("$.page.total").value(0));

        sendPendingEmails.execute();
        assertThat(mailbox(student.email())).contains("Bài mới toanh", "Tiểu luận");
        assertThat(mailbox(outsider.email())).doesNotContain("Bài mới toanh");
        assertThat(sendPendingEmails.execute()).as("không gửi lại email đã gửi").isZero();

        String first = ApiTestClient.read(api.get("/api/v1/notifications", student.token()),
                "$.page.items[0].id");
        var read = "/api/v1/notifications/" + first + "/read";
        // Đánh dấu thông báo của người khác không có tác dụng
        api.post(read, outsider.token(), null).andExpect(status().isNoContent());
        api.get("/api/v1/notifications", student.token()).andExpect(jsonPath("$.unread").value(2));
        api.post(read, student.token(), null).andExpect(status().isNoContent());
        api.get("/api/v1/notifications", student.token()).andExpect(jsonPath("$.unread").value(1));
    }
}
