package com.lms.course;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CourseApiIT {

    @Autowired WebApplicationContext context;

    @Test
    void courseTreeIsPersistedEditedAndVisibleOnlyToStaff() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newUser(false);
        var stranger = api.newUser(false);
        var course = CourseFixture.published(api, teacher, 2);
        var base = "/api/v1/courses/" + course.courseId();

        api.get(base, stranger.token()).andExpect(status().isForbidden());
        api.put(base + "/lessons/" + course.lessonIds().getFirst(), teacher.token(),
                        "{\"title\":\"Đã sửa\",\"data\":{\"markdown\":\"Tiếng Việt có dấu\"}}")
                .andExpect(status().isNoContent());
        api.delete(base + "/lessons/" + course.lessonIds().get(1), teacher.token())
                .andExpect(status().isNoContent());

        api.get(base, teacher.token())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.sections[0].lessons[*].title").value(contains("Đã sửa")))
                .andExpect(jsonPath("$.sections[0].lessons[0].data.markdown").value("Tiếng Việt có dấu"));
    }

    @Test
    void blankTitleIsRejected() throws Exception {
        var api = new ApiTestClient(context);

        api.post("/api/v1/courses", api.newUser(false).token(), "{\"title\":\" \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("validation_failed"));
    }
}
