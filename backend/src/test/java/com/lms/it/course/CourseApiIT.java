package com.lms.it.course;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import com.lms.support.TestAssets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CourseApiIT {

    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;

    @Test
    void courseTreeIsPersistedEditedAndVisibleOnlyToStaff() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var stranger = api.newStudent();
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
    void orderSettingsAndVisibilityArePersisted() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 2);
        var base = "/api/v1/courses/" + course.courseId();
        var first = course.lessonIds().get(0);
        var second = course.lessonIds().get(1);
        String sectionId = ApiTestClient.read(api.get(base, teacher.token()), "$.sections[0].id");

        api.put(base + "/sections/" + sectionId + "/lessons/order", teacher.token(),
                        "{\"ids\":[\"" + second + "\",\"" + first + "\"]}")
                .andExpect(status().isNoContent());
        api.put(base + "/lessons/" + second + "/settings", teacher.token(),
                        "{\"availableFrom\":\"2027-01-01T00:00:00Z\",\"attachments\":"
                                + "[{\"assetId\":\"" + TestAssets.readyDocument(jdbc, course.courseId())
                                + "\",\"name\":\"Bài giảng.pdf\"}]}")
                .andExpect(status().isNoContent());
        api.post(base + "/unpublish", teacher.token(), null).andExpect(status().isNoContent());

        api.get(base, teacher.token())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.sections[0].lessons[0].id").value(second))
                .andExpect(jsonPath("$.sections[0].lessons[0].availableFrom").value("2027-01-01T00:00:00Z"))
                .andExpect(jsonPath("$.sections[0].lessons[0].attachments[0].name").value("Bài giảng.pdf"));
    }

    @Test
    void blankTitleIsRejected() throws Exception {
        var api = new ApiTestClient(context);

        api.post("/api/v1/courses", api.newStudent().token(), "{\"title\":\" \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("validation_failed"));
    }
}
