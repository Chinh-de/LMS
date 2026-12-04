package com.lms.it.course;

import com.lms.TestcontainersConfiguration;
import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.course.CourseSummaryQuery.CourseSummary;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CourseSummaryQueryIT {

    @Autowired WebApplicationContext context;
    @Autowired CourseSummaryQuery summaries;

    @Test
    void returnsKnownCoursesOnceInTheOrderAsked() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var published = UUID.fromString(CourseFixture.published(api, teacher, 1).courseId());
        UUID draft = UUID.fromString(ApiTestClient.read(api.post("/api/v1/courses", teacher.token(),
                "{\"title\":\"Bản nháp\"}").andExpect(status().isCreated()), "$.id"));

        assertThat(summaries.summaries(List.of(draft, UUID.randomUUID(), published, draft))).containsExactly(
                new CourseSummary(draft, "Bản nháp", false),
                new CourseSummary(published, "Khóa thử", true));
        assertThat(summaries.summaries(List.of())).isEmpty();
    }
}
