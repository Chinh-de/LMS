package com.lms.it.identity;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Ma trận vai trò hệ thống và quyền theo khóa. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class RbacIT {

    @Autowired WebApplicationContext context;

    private ApiTestClient api;

    @BeforeEach
    void setUp() {
        api = new ApiTestClient(context);
    }

    private static String account(String email, String password) {
        return "{\"email\":\"" + email + "\",\"displayName\":\"Người mới\",\"password\":\"" + password + "\"}";
    }

    private static String member(ApiTestClient.TestUser user, String role) {
        return "{\"email\":\"" + user.email() + "\",\"role\":\"" + role + "\"}";
    }

    @Test
    void profileListsThePermissionsOfEachRole() throws Exception {
        api.get("/api/v1/auth/me", api.newStudent().token())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.permissions").value(containsInAnyOrder("COURSE_ENROLL")));
        api.get("/api/v1/auth/me", api.newInstructor().token())
                .andExpect(jsonPath("$.permissions").value(containsInAnyOrder("COURSE_CREATE")));
        api.get("/api/v1/auth/me", api.newAdmin().token())
                .andExpect(jsonPath("$.permissions")
                        .value(containsInAnyOrder("USER_MANAGE", "CATEGORY_MANAGE",
                                "PROMOTION_MANAGE", "REVIEW_MODERATE")));
    }

    @Test
    void onlyInstructorsCreateCoursesAndOnlyStudentsEnroll() throws Exception {
        var teacher = api.newInstructor();
        var student = api.newStudent();
        var admin = api.newAdmin();
        api.post("/api/v1/courses", student.token(), "{\"title\":\"X\"}").andExpect(status().isForbidden());
        api.post("/api/v1/courses", admin.token(), "{\"title\":\"X\"}").andExpect(status().isForbidden());

        var course = CourseFixture.published(api, teacher, 1);
        var enrollments = "/api/v1/courses/" + course.courseId() + "/enrollments";
        api.post(enrollments, api.newInstructor().token(), null).andExpect(status().isForbidden());
        api.post(enrollments, admin.token(), null).andExpect(status().isForbidden());
        api.post(enrollments, student.token(), null).andExpect(status().isCreated());

        // Trợ giảng là sinh viên được phân công, không học chính khóa mình hỗ trợ
        var assistant = api.newStudent();
        api.put("/api/v1/courses/" + course.courseId() + "/members", teacher.token(),
                member(assistant, "ASSISTANT")).andExpect(status().isNoContent());
        api.post(enrollments, assistant.token(), null).andExpect(status().isForbidden());
    }

    @Test
    void courseRolesRequireASuitableAccount() throws Exception {
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var members = "/api/v1/courses/" + course.courseId() + "/members";

        api.put(members, teacher.token(), member(api.newStudent(), "INSTRUCTOR"))
                .andExpect(status().isUnprocessableContent());
        api.put(members, teacher.token(), member(api.newAdmin(), "ASSISTANT"))
                .andExpect(status().isUnprocessableContent());
        api.put(members, teacher.token(), member(api.newInstructor(), "INSTRUCTOR"))
                .andExpect(status().isNoContent());
    }

    @Test
    void assistantsGradeButCannotSeeAnswersReportsOrSettings() throws Exception {
        var teacher = api.newInstructor();
        var assistant = api.newStudent();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        api.post(base + "/enrollment-code", teacher.token(), null).andExpect(status().is2xxSuccessful());
        api.put(base + "/members", teacher.token(), member(assistant, "ASSISTANT"))
                .andExpect(status().isNoContent());

        api.get(base, teacher.token())
                .andExpect(jsonPath("$.myRole").value("INSTRUCTOR"))
                .andExpect(jsonPath("$.permissions").value(containsInAnyOrder(
                        "COURSE_MANAGE", "SUBMISSION_GRADE", "DISCUSSION_MODERATE", "REPORT_VIEW")))
                .andExpect(jsonPath("$.enrollmentCode").isNotEmpty());
        api.get(base, assistant.token())
                .andExpect(jsonPath("$.myRole").value("ASSISTANT"))
                .andExpect(jsonPath("$.permissions").value(containsInAnyOrder(
                        "SUBMISSION_GRADE", "DISCUSSION_MODERATE")))
                .andExpect(jsonPath("$.enrollmentCode").isEmpty());

        api.get(base + "/assignments", assistant.token()).andExpect(status().isOk());
        for (var path : new String[] {"/questions", "/quizzes", "/report", "/members"}) {
            api.get(base + path, assistant.token()).andExpect(status().isForbidden());
        }
        api.get("/api/v1/courses/mine", assistant.token())
                .andExpect(jsonPath("$.items[0].myRole").value("ASSISTANT"));
    }

    @Test
    void anyoneCanRegisterButOnlyAsAStudent() throws Exception {
        var email = UUID.randomUUID() + "@lms.test";
        api.post("/api/v1/auth/register", null, account(email, "mat-khau-8"))
                .andExpect(status().isCreated());
        var login = api.post("/api/v1/auth/login", null,
                        "{\"email\":\"" + email + "\",\"password\":\"mat-khau-8\"}")
                .andExpect(status().isOk());
        String token = ApiTestClient.read(login, "$.accessToken");
        api.get("/api/v1/auth/me", token).andExpect(jsonPath("$.role").value("STUDENT"));

        api.post("/api/v1/auth/register", null, account(email.toUpperCase(), "mat-khau-8"))
                .andExpect(status().isConflict());
        api.post("/api/v1/auth/register", null, account(UUID.randomUUID() + "@lms.test", "ngan"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminsCreateAccountsWithARole() throws Exception {
        var admin = api.newAdmin();
        var body = "{\"email\":\"" + UUID.randomUUID() + "@lms.test\",\"displayName\":\"Giảng viên mới\","
                + "\"password\":\"mat-khau-8\",\"role\":\"INSTRUCTOR\"}";

        api.post("/api/v1/admin/users", api.newInstructor().token(), body).andExpect(status().isForbidden());
        api.post("/api/v1/admin/users", admin.token(), body).andExpect(status().isCreated());
        api.post("/api/v1/admin/users", admin.token(), body).andExpect(status().isConflict());
    }
}
