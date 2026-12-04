package com.lms.it.engagement;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import java.time.Duration;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.UUID;

import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class OverviewAndAuditIT {

    @Autowired WebApplicationContext context;

    @Test
    void anInstructorSeesNumbersForOwnCoursesOnly() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var busy = CourseFixture.published(api, teacher, 1);
        var quiet = CourseFixture.published(api, teacher, 1);
        CourseFixture.published(api, api.newInstructor(), 1);
        var both = api.newStudent();
        for (var student : new ApiTestClient.TestUser[] {both, api.newStudent()}) {
            api.post("/api/v1/courses/" + busy.courseId() + "/enrollments", student.token(), null)
                    .andExpect(status().isCreated());
        }
        api.post("/api/v1/courses/" + quiet.courseId() + "/enrollments", both.token(), null)
                .andExpect(status().isCreated());
        var thisMonth = YearMonth.now(ZoneId.of("Asia/Ho_Chi_Minh")).toString();

        api.get("/api/v1/teaching/overview", teacher.token())
                .andExpect(jsonPath("$.courseCount").value(2))
                .andExpect(jsonPath("$.publishedCount").value(2))
                // Một người học hai khóa chỉ tính một học viên, nhưng là hai lượt đăng ký
                .andExpect(jsonPath("$.studentCount").value(2))
                .andExpect(jsonPath("$.enrollmentCount").value(3))
                .andExpect(jsonPath("$.topCourses[0].courseId").value(busy.courseId()))
                .andExpect(jsonPath("$.topCourses[0].students").value(2))
                .andExpect(jsonPath("$.monthly").value(hasSize(6)))
                .andExpect(jsonPath("$.monthly[5].month").value(thisMonth))
                .andExpect(jsonPath("$.monthly[5].enrollments").value(3));
        api.get("/api/v1/teaching/overview", api.newStudent().token()).andExpect(status().isForbidden());
    }

    @Test
    void teachingNumbersSkipWithdrawnStudentsAndCoursesOnlyAssisted() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var own = CourseFixture.published(api, teacher, 1);
        var other = api.newInstructor();
        var assisted = CourseFixture.published(api, other, 1);
        api.put("/api/v1/courses/" + assisted.courseId() + "/members", other.token(),
                "{\"email\":\"" + teacher.email() + "\",\"role\":\"ASSISTANT\"}").andExpect(status().isNoContent());
        var empty = api.post("/api/v1/courses", teacher.token(), "{\"title\":\"Nháp\"}")
                .andExpect(status().isCreated());
        String emptyId = ApiTestClient.read(empty, "$.id");
        var stays = api.newStudent();
        var leaves = api.newStudent();
        for (var student : new ApiTestClient.TestUser[] {stays, leaves}) {
            api.post("/api/v1/courses/" + own.courseId() + "/enrollments", student.token(), null)
                    .andExpect(status().isCreated());
        }
        api.post("/api/v1/courses/" + assisted.courseId() + "/enrollments", stays.token(), null)
                .andExpect(status().isCreated());
        String leaving = ApiTestClient.read(api.get("/api/v1/enrollments", leaves.token()), "$.items[0].enrollmentId");
        api.delete("/api/v1/enrollments/" + leaving, leaves.token()).andExpect(status().isNoContent());

        api.get("/api/v1/teaching/overview", teacher.token())
                .andExpect(jsonPath("$.courseCount").value(2))
                .andExpect(jsonPath("$.publishedCount").value(1))
                .andExpect(jsonPath("$.studentCount").value(1))
                .andExpect(jsonPath("$.enrollmentCount").value(1))
                .andExpect(jsonPath("$.topCourses[0].courseId").value(own.courseId()))
                .andExpect(jsonPath("$.topCourses[0].students").value(1))
                .andExpect(jsonPath("$.topCourses[1].courseId").value(emptyId))
                .andExpect(jsonPath("$.topCourses[1].students").value(0))
                .andExpect(jsonPath("$.monthly[5].enrollments").value(1));
    }

    @Test
    void adminActionsAreCountedAndRecordedInTheAuditLog() throws Exception {
        var api = new ApiTestClient(context);
        var admin = api.newAdmin();
        var target = api.newStudent();
        var category = "Nhật ký " + UUID.randomUUID();
        var email = UUID.randomUUID() + "@lms.test";

        api.post("/api/v1/admin/users", admin.token(), "{\"email\":\"" + email
                + "\",\"displayName\":\"Mới\",\"password\":\"mat-khau-8\",\"role\":\"INSTRUCTOR\"}")
                .andExpect(status().isCreated());
        api.patch("/api/v1/admin/users/" + target.id(), admin.token(), "{\"role\":\"INSTRUCTOR\"}")
                .andExpect(status().isNoContent());
        api.patch("/api/v1/admin/users/" + target.id(), admin.token(), "{\"status\":\"LOCKED\"}")
                .andExpect(status().isNoContent());
        // Không đổi gì thì không ghi
        api.patch("/api/v1/admin/users/" + target.id(), admin.token(), "{\"status\":\"LOCKED\"}")
                .andExpect(status().isNoContent());
        String categoryId = ApiTestClient.read(api.post("/api/v1/admin/categories", admin.token(),
                "{\"name\":\"" + category + "\"}"), "$.id");
        api.delete("/api/v1/admin/categories/" + categoryId, admin.token()).andExpect(status().isNoContent());

        var log = "/api/v1/admin/audit-log?actorId=" + admin.id();
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> api.get(log, admin.token())
                .andExpect(jsonPath("$.total").value(5))
                .andExpect(jsonPath("$.items[*].detail").value(hasItem("Tạo tài khoản " + email + " (INSTRUCTOR)")))
                .andExpect(jsonPath("$.items[*].detail").value(hasItem(
                        "Đổi vai trò " + target.email() + ": STUDENT sang INSTRUCTOR")))
                .andExpect(jsonPath("$.items[*].detail").value(hasItem("Khóa tài khoản " + target.email())))
                .andExpect(jsonPath("$.items[*].detail").value(hasItem("Tạo danh mục " + category)))
                .andExpect(jsonPath("$.items[*].detail").value(hasItem("Xóa danh mục " + category))));
        api.get(log, api.newInstructor().token()).andExpect(status().isForbidden());

        api.get("/api/v1/admin/overview", admin.token())
                .andExpect(jsonPath("$.usersByRole.ADMIN").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.lockedUsers").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.publishedCourses").isNumber())
                .andExpect(jsonPath("$.enrollments").isNumber())
                .andExpect(jsonPath("$.monthly.length()").value(6))
                .andExpect(jsonPath("$.topCourses").isArray());
        api.get("/api/v1/admin/overview", api.newStudent().token()).andExpect(status().isForbidden());
    }
}
