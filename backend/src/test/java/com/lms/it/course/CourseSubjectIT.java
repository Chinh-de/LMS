package com.lms.it.course;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CourseSubjectIT {

    @Autowired WebApplicationContext context;

    @Test
    void guestsFilterPublishedCoursesBySubject() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var subject = "Môn " + UUID.randomUUID();
        var base = "/api/v1/courses/" + course.courseId();

        api.put(base + "/category", teacher.token(), "{\"subject\":\" " + subject + " \"}")
                .andExpect(status().isNoContent());
        api.get(base, teacher.token()).andExpect(jsonPath("$.subject").value(subject));
        api.get("/api/v1/courses/subjects", null).andExpect(jsonPath("$").value(hasItem(subject)));
        api.get("/api/v1/courses?subject=" + subject, null)
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].subject").value(subject));
        api.get("/api/v1/courses?subject=Không có", null).andExpect(jsonPath("$.total").value(0));
        // Không gửi môn thì giữ môn cũ
        api.put(base + "/category", teacher.token(), "{}").andExpect(status().isNoContent());
        api.get(base, teacher.token()).andExpect(jsonPath("$.subject").value(subject));
    }
}
