package com.lms.it.engagement;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CourseReportIT {

    @Autowired WebApplicationContext context;

    @Test
    void staffSeeAndExportProgressAndScores() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        var finisher = api.newStudent();
        var starter = api.newStudent();
        String enrollmentId = ApiTestClient.read(api.post(base + "/enrollments", finisher.token(), null), "$.id");
        api.post(base + "/enrollments", starter.token(), null).andExpect(status().isCreated());
        api.post("/api/v1/enrollments/" + enrollmentId + "/lessons/" + course.lessonIds().getFirst()
                + "/completion", finisher.token(), null).andExpect(status().isOk());

        String assignmentId = ApiTestClient.read(api.post(base + "/assignments", teacher.token(),
                "{\"title\":\"Bài\",\"instructions\":\"x\",\"maxScore\":10,\"dueAt\":\""
                        + Instant.now().plusSeconds(3600) + "\"}"), "$.id");
        api.put("/api/v1/assignments/" + assignmentId + "/submission", finisher.token(),
                "{\"text\":\"bài\",\"files\":[]}").andExpect(status().isNoContent());
        String submissionId = ApiTestClient.read(api.get("/api/v1/assignments/" + assignmentId
                + "/submissions", teacher.token()), "$.items[0].id");
        api.put("/api/v1/submissions/" + submissionId + "/grade", teacher.token(),
                "{\"score\":8,\"comment\":\"\"}").andExpect(status().isNoContent());

        api.get(base + "/report", finisher.token()).andExpect(status().isForbidden());
        api.get(base + "/report/export?format=pdf", finisher.token()).andExpect(status().isForbidden());
        api.get(base + "/report", teacher.token()).andExpect(status().isOk())
                .andExpect(jsonPath("$.studentCount").value(2))
                .andExpect(jsonPath("$.completionRate").value(50))
                .andExpect(jsonPath("$.averageScore").value(80));
        api.get(base + "/report/export?format=pdf", teacher.token()).andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"));
        api.get(base + "/report/export?format=xlsx", teacher.token()).andExpect(status().isOk())
                .andExpect(content().contentType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        api.get(base + "/report/export?format=doc", teacher.token())
                .andExpect(status().isUnprocessableContent());
    }
}
