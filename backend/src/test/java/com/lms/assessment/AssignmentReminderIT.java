package com.lms.assessment;

import com.lms.TestcontainersConfiguration;
import com.lms.assessment.application.usecase.RemindDueAssignmentsUseCase;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import java.time.Duration;
import java.time.Instant;

import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class AssignmentReminderIT {

    private static final String TITLES = "$.page.items[*].title";

    @Autowired WebApplicationContext context;
    @Autowired RemindDueAssignmentsUseCase reminders;

    @Test
    void onlyStudentsWhoHaveNotSubmittedAreRemindedOnce() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        var waiting = api.newStudent();
        var done = api.newStudent();
        for (var learner : new ApiTestClient.TestUser[]{waiting, done}) {
            api.post(base + "/enrollments", learner.token(), null).andExpect(status().isCreated());
        }
        var soon = assignment(api, teacher, base, "Sắp hết hạn", Duration.ofHours(5));
        assignment(api, teacher, base, "Còn lâu", Duration.ofDays(5));
        api.put("/api/v1/assignments/" + soon + "/submission", done.token(), "{\"text\":\"Xong\",\"files\":[]}")
                .andExpect(status().is2xxSuccessful());

        reminders.execute();
        reminders.execute();

        // hai thông báo bài mới và đúng một lời nhắc
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> api.get("/api/v1/notifications", waiting.token())
                .andExpect(jsonPath(TITLES, hasItem("Sắp đến hạn: Sắp hết hạn")))
                .andExpect(jsonPath("$.page.total").value(3)));
        api.get("/api/v1/notifications", waiting.token())
                .andExpect(jsonPath(TITLES, not(hasItem("Sắp đến hạn: Còn lâu"))));
        api.get("/api/v1/notifications", done.token())
                .andExpect(jsonPath(TITLES, not(hasItem("Sắp đến hạn: Sắp hết hạn"))));
    }

    private static String assignment(ApiTestClient api, ApiTestClient.TestUser teacher, String base,
                                     String title, Duration left) throws Exception {
        var body = "{\"title\":\"" + title + "\",\"instructions\":\"Viết\",\"maxScore\":10,\"dueAt\":\""
                + Instant.now().plus(left) + "\"}";
        return ApiTestClient.read(api.post(base + "/assignments", teacher.token(), body)
                .andExpect(status().isCreated()), "$.id");
    }
}
