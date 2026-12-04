package com.lms;

import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class StaffInboxIT {

    @Autowired WebApplicationContext context;

    @Test
    void adminsFilterAccountsAndResetPasswords() throws Exception {
        var api = new ApiTestClient(context);
        var admin = api.newAdmin();
        var student = api.newStudent();
        var users = "/api/v1/admin/users";

        api.get(users + "?q=" + student.email(), admin.token()).andExpect(jsonPath("$.page.total").doesNotExist())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].email").value(student.email()));
        api.get(users + "?q=" + student.email() + "&role=ADMIN", admin.token()).andExpect(jsonPath("$.total").value(0));
        api.get(users + "?q=" + student.email() + "&status=LOCKED", admin.token()).andExpect(jsonPath("$.total").value(0));
        // Ký tự đại diện được hiểu theo nghĩa đen
        api.get(users + "?q=%25%25%25", admin.token()).andExpect(jsonPath("$.total").value(0));

        var reset = users + "/" + student.id() + "/password";
        api.put(reset, student.token(), "{\"password\":\"mat-khau-moi\"}").andExpect(status().isForbidden());
        api.put(reset, admin.token(), "{\"password\":\"ngan\"}").andExpect(status().isBadRequest());
        api.put(users + "/" + admin.id() + "/password", admin.token(), "{\"password\":\"mat-khau-moi\"}")
                .andExpect(status().isUnprocessableContent());
        api.put(reset, admin.token(), "{\"password\":\"mat-khau-moi\"}").andExpect(status().isNoContent());
        api.get("/api/v1/auth/me", student.token()).andExpect(status().isUnauthorized());
        api.post("/api/v1/auth/login", null,
                        "{\"email\":\"" + student.email() + "\",\"password\":\"mat-khau-moi\"}")
                .andExpect(status().isOk());
    }

    @Test
    void staffSeeWorkAndQuestionsAcrossTheirCourses() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var assistant = api.newStudent();
        var student = api.newStudent();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        api.put(base + "/members", teacher.token(), "{\"email\":\"" + assistant.email() + "\",\"role\":\"ASSISTANT\"}")
                .andExpect(status().isNoContent());
        api.post(base + "/enrollments", student.token(), null).andExpect(status().isCreated());
        String assignment = ApiTestClient.read(api.post(base + "/assignments", teacher.token(),
                "{\"title\":\"Tiểu luận\",\"instructions\":\"Viết\",\"maxScore\":10,\"dueAt\":\""
                        + Instant.now().plusSeconds(3600) + "\"}").andExpect(status().isCreated()), "$.id");
        api.put("/api/v1/assignments/" + assignment + "/submission", student.token(), "{\"text\":\"Bài\",\"files\":[]}")
                .andExpect(status().is2xxSuccessful());
        String lesson = ApiTestClient.read(api.get(base, teacher.token()), "$.sections[0].lessons[0].id");
        var posts = base + "/lessons/" + lesson + "/questions-and-answers";
        String question = ApiTestClient.read(api.post(posts, student.token(), "{\"body\":\"Hỏi **gì đó**\"}")
                .andExpect(status().isCreated()), "$.id");

        for (var staff : new ApiTestClient.TestUser[]{teacher, assistant}) {
            api.get("/api/v1/teaching/submissions?graded=false", staff.token())
                    .andExpect(jsonPath("$.total").value(1))
                    .andExpect(jsonPath("$.items[0].assignmentTitle").value("Tiểu luận"))
                    .andExpect(jsonPath("$.items[0].assignmentId").value(assignment))
                    .andExpect(jsonPath("$.items[0].maxScore").value(10))
                    .andExpect(jsonPath("$.items[0].studentId").value(student.id().toString()))
                    .andExpect(jsonPath("$.items[0].studentName").value("Người dùng thử"))
                    .andExpect(jsonPath("$.items[0].text").value("Bài"))
                    .andExpect(jsonPath("$.items[0].courseId").value(course.courseId()));
            api.get("/api/v1/teaching/questions?unanswered=true", staff.token())
                    .andExpect(jsonPath("$.total").value(1))
                    .andExpect(jsonPath("$.items[0].courseId").value(course.courseId()))
                    .andExpect(jsonPath("$.items[0].question.authorName").value("Người dùng thử"))
                    .andExpect(jsonPath("$.items[0].question.fromStaff").value(false))
                    .andExpect(jsonPath("$.items[0].lessonId").value(lesson));
        }
        // Người ngoài không thấy gì, và không lọc được vào khóa của người khác
        var outsider = api.newInstructor();
        api.get("/api/v1/teaching/submissions", outsider.token()).andExpect(jsonPath("$.total").value(0));
        api.get("/api/v1/teaching/submissions?courseId=" + course.courseId(), outsider.token())
                .andExpect(status().isForbidden());
        api.get("/api/v1/teaching/questions?courseId=" + course.courseId(), student.token())
                .andExpect(status().isForbidden());

        String submission = ApiTestClient.read(
                api.get("/api/v1/teaching/submissions?assignmentId=" + assignment, assistant.token()), "$.items[0].id");
        api.put("/api/v1/submissions/" + submission + "/grade", assistant.token(), "{\"score\":8,\"comment\":\"Ổn\"}")
                .andExpect(status().isNoContent());
        api.get("/api/v1/teaching/submissions?graded=false", teacher.token()).andExpect(jsonPath("$.total").value(0));
        api.get("/api/v1/teaching/submissions?graded=true", teacher.token()).andExpect(jsonPath("$.items[0].score").value(8));

        api.post(posts, assistant.token(), "{\"parentId\":\"" + question + "\",\"body\":\"Trả lời\"}")
                .andExpect(status().isCreated());
        api.get("/api/v1/teaching/questions?unanswered=true", teacher.token()).andExpect(jsonPath("$.total").value(0));
        api.get("/api/v1/teaching/questions?courseId=" + course.courseId() + "&lessonId=" + lesson, teacher.token())
                .andExpect(jsonPath("$.items[0].question.replies.length()").value(1))
                .andExpect(jsonPath("$.items[0].question.replies[0].fromStaff").value(true));
        // Lọc theo khóa khác của người khác vẫn bị chặn dù người này có khóa riêng
        var otherCourse = CourseFixture.published(api, outsider, 1);
        api.get("/api/v1/teaching/questions?courseId=" + otherCourse.courseId(), teacher.token())
                .andExpect(status().isForbidden());
        api.get("/api/v1/teaching/questions", outsider.token()).andExpect(jsonPath("$.total").value(0));
    }
}
