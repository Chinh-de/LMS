package com.lms.it.learning;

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

import java.time.Duration;

import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class LearningPathIT {

    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;

    private static String enroll(ApiTestClient api, ApiTestClient.TestUser student, CourseFixture course)
            throws Exception {
        var response = api.post("/api/v1/courses/" + course.courseId() + "/enrollments",
                student.token(), null).andExpect(status().isCreated());
        return ApiTestClient.read(response, "$.id");
    }

    private static String completion(String enrollmentId, String lessonId) {
        return "/api/v1/enrollments/" + enrollmentId + "/lessons/" + lessonId + "/completion";
    }

    @Test
    void theLearningPageShowsWhichLessonsAreOpen() throws Exception {
        var api = new ApiTestClient(context);
        var course = CourseFixture.published(api, api.newInstructor(), 2);
        var student = api.newStudent();
        var learning = "/api/v1/courses/" + course.courseId() + "/learning";
        var first = course.lessonIds().get(0);
        var second = course.lessonIds().get(1);

        api.get(learning, student.token()).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("not_enrolled"));
        var enrollmentId = enroll(api, student, course);

        api.get(learning, student.token()).andExpect(status().isOk())
                .andExpect(jsonPath("$.enrollmentId").value(enrollmentId))
                .andExpect(jsonPath("$.title").value("Khóa thử"))
                .andExpect(jsonPath("$.lessons[0].sectionTitle").value("Chương 1"))
                .andExpect(jsonPath("$.lessons[0].lockReason").isEmpty())
                .andExpect(jsonPath("$.lessons[1].lockReason").value("PREVIOUS_NOT_COMPLETED"));
        api.get(learning + "/lessons/" + first, student.token()).andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("ARTICLE"))
                .andExpect(jsonPath("$.data.markdown").value("x"));
        api.get(learning + "/lessons/" + second, student.token()).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("lesson_locked"));
        api.post(completion(enrollmentId, second), student.token(), null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("lesson_locked"));

        api.post(completion(enrollmentId, first), student.token(), null).andExpect(status().isOk());

        api.get(learning, student.token())
                .andExpect(jsonPath("$.progressPercent").value(50))
                .andExpect(jsonPath("$.lessons[0].completed").value(true))
                .andExpect(jsonPath("$.lessons[1].lockReason").isEmpty());
        api.get("/api/v1/enrollments", student.token()).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].courseId").value(course.courseId()))
                .andExpect(jsonPath("$.items[0].title").value("Khóa thử"))
                .andExpect(jsonPath("$.items[0].progressPercent").value(50));
        api.get("/api/v1/enrollments", api.newStudent().token())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void filesOfALockedLessonCannotBeDownloaded() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 2);
        var asset = TestAssets.readyDocument(jdbc, course.courseId());
        api.put("/api/v1/courses/" + course.courseId() + "/lessons/" + course.lessonIds().get(1)
                        + "/settings", teacher.token(),
                        "{\"attachments\":[{\"assetId\":\"" + asset + "\",\"name\":\"tai-lieu.pdf\"}]}")
                .andExpect(status().isNoContent());
        var student = api.newStudent();
        var enrollmentId = enroll(api, student, course);
        var download = "/api/v1/media/" + asset + "/download";

        api.post(download, student.token(), null).andExpect(status().isForbidden());

        api.post(completion(enrollmentId, course.lessonIds().get(0)), student.token(), null)
                .andExpect(status().isOk());
        api.post(download, student.token(), null).andExpect(status().isOk());
    }

    @Test
    void aStudentFinishesTheCourseWhenTheTeacherRemovesTheRemainingLesson() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 2);
        var student = api.newStudent();
        var enrollmentId = enroll(api, student, course);
        api.post(completion(enrollmentId, course.lessonIds().get(0)), student.token(), null)
                .andExpect(status().isOk());

        api.delete("/api/v1/courses/" + course.courseId() + "/lessons/" + course.lessonIds().get(1),
                teacher.token()).andExpect(status().isNoContent());

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                api.get("/api/v1/courses/" + course.courseId() + "/learning", student.token())
                        .andExpect(jsonPath("$.completed").value(true))
                        .andExpect(jsonPath("$.progressPercent").value(100)));
    }

    @Test
    void theCertificateIsAvailableOnlyAfterFinishingTheCourse() throws Exception {
        var api = new ApiTestClient(context);
        var course = CourseFixture.published(api, api.newInstructor(), 1);
        var student = api.newStudent();
        var enrollmentId = enroll(api, student, course);
        var certificate = "/api/v1/enrollments/" + enrollmentId + "/certificate";

        api.get(certificate, student.token()).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("course_not_completed"));
        api.post(completion(enrollmentId, course.lessonIds().getFirst()), student.token(), null)
                .andExpect(status().isOk());

        api.get(certificate, student.token()).andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"));
        api.get(certificate, api.newStudent().token()).andExpect(status().isForbidden());
    }

    @Test
    void anyoneCanVerifyACertificateCodeButOnlyForAFinishedCourse() throws Exception {
        var api = new ApiTestClient(context);
        var course = CourseFixture.published(api, api.newInstructor(), 1);
        var student = api.newStudent();
        var enrollmentId = enroll(api, student, course);
        var verify = "/api/v1/certificates/" + enrollmentId;

        // Chưa học xong thì mã không phải chứng chỉ; cùng một lỗi như mã không tồn tại
        api.get(verify, null).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("certificate_not_found"));
        api.post(completion(enrollmentId, course.lessonIds().getFirst()), student.token(), null)
                .andExpect(status().isOk());

        api.get(verify, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").isNotEmpty())
                .andExpect(jsonPath("$.courseTitle").isNotEmpty())
                .andExpect(jsonPath("$.completedAt").isNotEmpty())
                .andExpect(jsonPath("$.email").doesNotExist());
        api.get("/api/v1/certificates/" + java.util.UUID.randomUUID(), null).andExpect(status().isNotFound());
    }
}
