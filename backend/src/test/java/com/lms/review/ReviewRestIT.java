package com.lms.review;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ReviewRestIT {

    @Autowired WebApplicationContext context;

    @Test
    void guestBrowsesPublishedReviewsAndDraftReturns404() throws Exception {
        var api = new ApiTestClient(context);
        var instructor = api.newInstructor();
        var published = CourseFixture.published(api, instructor, 1).courseId();

        var draftRes = api.post("/api/v1/courses", instructor.token(), "{\"title\":\"Khóa nháp\"}")
                .andExpect(status().isCreated());
        var draftId = ApiTestClient.read(draftRes, "$.id");

        api.get("/api/v1/courses/" + published + "/reviews", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.average").value(0.0))
                .andExpect(jsonPath("$.count").value(0));

        api.get("/api/v1/courses/" + draftId + "/reviews", null)
                .andExpect(status().isNotFound());
    }

    @Test
    void studentLifecycleAndModerationFlow() throws Exception {
        var api = new ApiTestClient(context);
        var admin = api.newAdmin();
        var instructor = api.newInstructor();
        var student = api.newStudent();
        var outsider = api.newStudent();
        var courseId = CourseFixture.published(api, instructor, 1).courseId();

        // Chưa ghi danh thì bị chặn 403
        api.put("/api/v1/courses/" + courseId + "/reviews/mine", outsider.token(),
                        "{\"rating\":5,\"comment\":\"Hay\"}")
                .andExpect(status().isForbidden());

        // Ghi danh miễn phí rồi đánh giá và ghi đè
        api.post("/api/v1/courses/" + courseId + "/enrollments", student.token(), null)
                .andExpect(status().isCreated());

        var created = api.put("/api/v1/courses/" + courseId + "/reviews/mine", student.token(),
                        "{\"rating\":3,\"comment\":\"Tạm\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(3))
                .andExpect(content().string(not(containsString(student.email()))));
        var reviewId = ApiTestClient.read(created, "$.id");

        api.put("/api/v1/courses/" + courseId + "/reviews/mine", student.token(),
                        "{\"rating\":5,\"comment\":\"Tuyệt vời\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(reviewId))
                .andExpect(jsonPath("$.rating").value(5));

        api.get("/api/v1/courses/" + courseId + "/reviews/mine", student.token())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comment").value("Tuyệt vời"));

        // Khách xem được khi chưa đăng nhập
        api.get("/api/v1/courses/" + courseId + "/reviews", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.average").value(5.0))
                .andExpect(jsonPath("$.count").value(1));

        // Chỉ người có REVIEW_MODERATE mới ẩn/xem danh sách kiểm duyệt
        api.get("/api/v1/reviews", student.token()).andExpect(status().isForbidden());
        api.get("/api/v1/reviews", admin.token())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(reviewId));

        api.put("/api/v1/reviews/" + reviewId + "/hidden", admin.token(), "{\"hidden\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hidden").value(true));

        // Bị ẩn thì không tính vào trung bình; sửa vẫn giữ ẩn
        api.get("/api/v1/courses/" + courseId + "/reviews", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));

        api.put("/api/v1/courses/" + courseId + "/reviews/mine", student.token(),
                        "{\"rating\":4,\"comment\":\"Sửa lại\"}")
                .andExpect(status().isOk());

        api.get("/api/v1/courses/" + courseId + "/reviews", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));

        // Hiện lại rồi tự xóa
        api.put("/api/v1/reviews/" + reviewId + "/hidden", admin.token(), "{\"hidden\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hidden").value(false));

        api.delete("/api/v1/courses/" + courseId + "/reviews/mine", student.token())
                .andExpect(status().isNoContent());

        api.get("/api/v1/courses/" + courseId + "/reviews/mine", student.token())
                .andExpect(status().isNotFound());
    }
}
