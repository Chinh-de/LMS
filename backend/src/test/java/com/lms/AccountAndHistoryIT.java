package com.lms;

import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Hồ sơ, đổi mật khẩu, lịch sử làm bài và hủy đăng ký. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class AccountAndHistoryIT {

    private static final String OLD_PASSWORD = "test-password";

    @Autowired WebApplicationContext context;

    private static String login(ApiTestClient.TestUser user, String password) {
        return "{\"email\":\"" + user.email() + "\",\"password\":\"" + password + "\"}";
    }

    private static String change(String current, String next) {
        return "{\"currentPassword\":\"" + current + "\",\"newPassword\":\"" + next + "\"}";
    }

    @Test
    void peopleRenameThemselvesAndChangeTheirPassword() throws Exception {
        var api = new ApiTestClient(context);
        var user = api.newStudent();

        api.put("/api/v1/auth/me", user.token(), "{\"displayName\":\"  Tên mới  \"}")
                .andExpect(status().isNoContent());
        api.get("/api/v1/auth/me", user.token()).andExpect(jsonPath("$.displayName").value("Tên mới"));
        api.put("/api/v1/auth/me", user.token(), "{\"displayName\":\" \"}").andExpect(status().isBadRequest());

        // Sai mật khẩu hiện tại trả 422 chứ không phải 401, để web không đăng xuất người dùng
        api.put("/api/v1/auth/me/password", user.token(), change("sai-mat-khau", "mat-khau-moi"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("wrong_password"));
        api.put("/api/v1/auth/me/password", user.token(), change(OLD_PASSWORD, "ngan"))
                .andExpect(status().isBadRequest());
        api.put("/api/v1/auth/me/password", user.token(), change(OLD_PASSWORD, "mat-khau-moi"))
                .andExpect(status().isNoContent());

        // Token cấp trước khi đổi mật khẩu không dùng được nữa
        api.get("/api/v1/auth/me", user.token()).andExpect(status().isUnauthorized());
        api.post("/api/v1/auth/login", null, login(user, OLD_PASSWORD))
                .andExpect(status().isUnprocessableContent());
        api.post("/api/v1/auth/login", null, login(user, "mat-khau-moi")).andExpect(status().isOk());
    }

    @Test
    void guessingTheCurrentPasswordIsLimited() throws Exception {
        var api = new ApiTestClient(context);
        var user = api.newStudent();
        for (int i = 0; i < 5; i++) {
            api.put("/api/v1/auth/me/password", user.token(), change("doan-lan-" + i, "mat-khau-moi"))
                    .andExpect(status().isUnprocessableContent());
        }
        api.put("/api/v1/auth/me/password", user.token(), change(OLD_PASSWORD, "mat-khau-moi"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void leavingACourseKeepsProgressForALaterReturn() throws Exception {
        var api = new ApiTestClient(context);
        var course = CourseFixture.published(api, api.newInstructor(), 2);
        var student = api.newStudent();
        var enrollments = "/api/v1/courses/" + course.courseId() + "/enrollments";
        var learning = "/api/v1/courses/" + course.courseId() + "/learning";
        String id = ApiTestClient.read(api.post(enrollments, student.token(), null), "$.id");
        var completion = "/api/v1/enrollments/" + id + "/lessons/" + course.lessonIds().getFirst() + "/completion";
        api.post(completion, student.token(), null).andExpect(status().isOk());

        api.delete("/api/v1/enrollments/" + id, api.newStudent().token()).andExpect(status().isForbidden());
        api.delete("/api/v1/enrollments/" + id, student.token()).andExpect(status().isNoContent());

        api.get(learning, student.token()).andExpect(status().isForbidden());
        api.post(completion, student.token(), null).andExpect(status().isNotFound());
        api.get("/api/v1/enrollments", student.token()).andExpect(jsonPath("$.total").value(0));

        api.post(enrollments, student.token(), null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id));
        api.get(learning, student.token()).andExpect(jsonPath("$.progressPercent").value(50));
        api.post(enrollments, student.token(), null).andExpect(status().isConflict());
    }

    @Test
    void aFinishedCourseCannotBeLeft() throws Exception {
        var api = new ApiTestClient(context);
        var course = CourseFixture.published(api, api.newInstructor(), 1);
        var student = api.newStudent();
        String id = ApiTestClient.read(api.post("/api/v1/courses/" + course.courseId() + "/enrollments",
                student.token(), null), "$.id");
        api.post("/api/v1/enrollments/" + id + "/lessons/" + course.lessonIds().getFirst() + "/completion",
                student.token(), null).andExpect(status().isOk());

        api.delete("/api/v1/enrollments/" + id, student.token())
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("course_completed"));
    }
}
