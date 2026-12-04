package com.lms.it.learning;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class MyEnrollmentsIT {

    @Autowired WebApplicationContext context;

    @Test
    void listsCoursesWithProgressOverActiveLessonsOfPublishedCourses() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var student = api.newStudent();
        var main = CourseFixture.published(api, teacher, 3);
        var single = CourseFixture.published(api, teacher, 1);
        var left = CourseFixture.published(api, teacher, 1);
        var mainEnrollment = enroll(api, student, main);
        var singleEnrollment = enroll(api, student, single);
        var leftEnrollment = enroll(api, student, left);
        api.delete("/api/v1/enrollments/" + leftEnrollment, student.token()).andExpect(status().isNoContent());

        complete(api, student, singleEnrollment, single.lessonIds().getFirst());
        complete(api, student, mainEnrollment, main.lessonIds().getFirst());

        // Hoạt động gần nhất trước; khóa đã hủy đăng ký không có trong danh sách
        api.get("/api/v1/enrollments", student.token())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[0].enrollmentId").value(mainEnrollment))
                .andExpect(jsonPath("$.items[0].courseId").value(main.courseId()))
                .andExpect(jsonPath("$.items[0].title").value("Khóa thử"))
                .andExpect(jsonPath("$.items[0].published").value(true))
                .andExpect(jsonPath("$.items[0].progressPercent").value(33))
                .andExpect(jsonPath("$.items[0].completed").value(false))
                .andExpect(jsonPath("$.items[1].enrollmentId").value(singleEnrollment))
                .andExpect(jsonPath("$.items[1].progressPercent").value(100))
                .andExpect(jsonPath("$.items[1].completed").value(true));

        // Bài đã xóa không tính vào tổng
        var base = "/api/v1/courses/" + main.courseId();
        api.delete(base + "/lessons/" + main.lessonIds().getLast(), teacher.token())
                .andExpect(status().isNoContent());
        api.get("/api/v1/enrollments", student.token())
                .andExpect(jsonPath("$.items[0].progressPercent").value(50));

        // Khóa đang ẩn: không có bài nào để tính tiến độ
        api.post(base + "/unpublish", teacher.token(), null).andExpect(status().isNoContent());
        api.get("/api/v1/enrollments", student.token())
                .andExpect(jsonPath("$.items[0].published").value(false))
                .andExpect(jsonPath("$.items[0].progressPercent").value(0));

        api.get("/api/v1/enrollments?page=1&size=1", student.token())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].enrollmentId").value(singleEnrollment));
    }

    private static String enroll(ApiTestClient api, ApiTestClient.TestUser student, CourseFixture course)
            throws Exception {
        return ApiTestClient.read(api.post("/api/v1/courses/" + course.courseId() + "/enrollments",
                student.token(), null).andExpect(status().isCreated()), "$.id");
    }

    private static void complete(ApiTestClient api, ApiTestClient.TestUser student, String enrollmentId,
                                 String lessonId) throws Exception {
        api.post("/api/v1/enrollments/" + enrollmentId + "/lessons/" + lessonId + "/completion",
                student.token(), null).andExpect(status().isOk());
    }
}
