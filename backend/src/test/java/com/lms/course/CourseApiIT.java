package com.lms.course;

import com.lms.TestcontainersConfiguration;
import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.support.ApiTestClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CourseApiIT {

    @Autowired WebApplicationContext context;
    @Autowired CourseOutlineQuery outlines;

    @Test
    void instructorBuildsAndPublishesACourseThatPersists() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newUser(false);
        var stranger = api.newUser(false);

        var created = api.post("/api/v1/courses", teacher.token(), "{\"title\":\"Kiến trúc\"}")
                .andExpect(status().isCreated());
        String courseId = ApiTestClient.read(created, "$.id");
        var base = "/api/v1/courses/" + courseId;

        api.post(base + "/lessons", stranger.token(), "{\"title\":\"Bài 1\"}")
                .andExpect(status().isForbidden());
        api.post(base + "/lessons", teacher.token(), "{\"title\":\"Bài 1\"}")
                .andExpect(status().isCreated());
        api.post(base + "/lessons", teacher.token(), "{\"title\":\"Bài 2\"}")
                .andExpect(status().isCreated());
        api.post(base + "/publish", teacher.token(), null).andExpect(status().isNoContent());

        assertThat(outlines.findPublished(UUID.fromString(courseId))).hasValueSatisfying(outline ->
                assertThat(outline.lessons()).extracting("title").containsExactly("Bài 1", "Bài 2"));
    }

    @Test
    void blankTitleIsRejected() throws Exception {
        var api = new ApiTestClient(context);

        api.post("/api/v1/courses", api.newUser(false).token(), "{\"title\":\" \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("validation_failed"));
    }
}
