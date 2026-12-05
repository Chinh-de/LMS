package com.lms.it.assessment;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class AssignmentIT {

    private static final byte[] PDF = "%PDF-1.7\nbai nop".getBytes();

    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;

    /** Tải một file PDF qua đúng luồng thật: xin URL, PUT lên kho, xác nhận. */
    private static String uploadPdf(ApiTestClient api, ApiTestClient.TestUser user, String courseId)
            throws Exception {
        var ticket = api.post("/api/v1/courses/" + courseId + "/media", user.token(),
                        "{\"fileName\":\"bai.pdf\",\"contentType\":\"application/pdf\",\"size\":" + PDF.length + "}")
                .andExpect(status().isCreated());
        String url = ApiTestClient.read(ticket, "$.uploadUrl");
        try (var http = HttpClient.newHttpClient()) {
            var put = http.send(HttpRequest.newBuilder(URI.create(url))
                            .header("Content-Type", "application/pdf")
                            .PUT(HttpRequest.BodyPublishers.ofByteArray(PDF)).build(),
                    HttpResponse.BodyHandlers.discarding());
            assertThat(put.statusCode()).isEqualTo(200);
        }
        String assetId = ApiTestClient.read(ticket, "$.assetId");
        api.post("/api/v1/media/" + assetId + "/complete", user.token(), null)
                .andExpect(status().is2xxSuccessful());
        return assetId;
    }

    private static String submission(String assetId) {
        return "{\"text\":\"Bài làm\",\"files\":[{\"assetId\":\"" + assetId + "\",\"name\":\"bai.pdf\"}]}";
    }

    @Test
    void studentsSubmitFilesAndStaffGradeThem() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        var student = api.newStudent();
        var classmate = api.newStudent();
        var outsider = api.newStudent();
        for (var learner : new ApiTestClient.TestUser[]{student, classmate}) {
            api.post(base + "/enrollments", learner.token(), null).andExpect(status().isCreated());
        }
        var body = "{\"title\":\"Tiểu luận\",\"instructions\":\"Nộp PDF\",\"maxScore\":10,\"dueAt\":\""
                + Instant.now().plusSeconds(3600) + "\"}";
        api.post(base + "/assignments", student.token(), body).andExpect(status().isForbidden());
        String assignmentId = ApiTestClient.read(api.post(base + "/assignments", teacher.token(), body)
                .andExpect(status().isCreated()), "$.id");
        var assignment = "/api/v1/assignments/" + assignmentId;
        api.get(base + "/assignments", student.token()).andExpect(jsonPath("$[0].title").value("Tiểu luận"));
        api.get(base + "/assignments", outsider.token()).andExpect(status().isForbidden());

        // Học viên không được tải video, người ngoài không được tải gì
        api.post(base + "/media", student.token(),
                        "{\"fileName\":\"a.mp4\",\"contentType\":\"video/mp4\",\"size\":10}")
                .andExpect(status().isForbidden());
        api.post(base + "/media", outsider.token(),
                        "{\"fileName\":\"a.pdf\",\"contentType\":\"application/pdf\",\"size\":10}")
                .andExpect(status().isForbidden());
        var file = uploadPdf(api, student, course.courseId());

        // Bạn cùng lớp không xem, không nộp được file của người khác
        api.get("/api/v1/media/" + file, classmate.token()).andExpect(status().isForbidden());
        api.post("/api/v1/media/" + file + "/download", classmate.token(), null)
                .andExpect(status().isForbidden());
        api.put(assignment + "/submission", classmate.token(), submission(file))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("file_not_usable"));
        api.put(assignment + "/submission", outsider.token(), submission(file))
                .andExpect(status().isForbidden());

        api.put(assignment + "/submission", student.token(), submission(file))
                .andExpect(status().isNoContent());
        api.post("/api/v1/media/" + file + "/download", student.token(), null).andExpect(status().isOk());
        api.post("/api/v1/media/" + file + "/download", teacher.token(), null).andExpect(status().isOk());

        api.get(assignment + "/submissions", student.token()).andExpect(status().isForbidden());
        String submissionId = ApiTestClient.read(api.get(assignment + "/submissions", teacher.token())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].studentName").isNotEmpty()), "$.items[0].id");
        var graded = "/api/v1/submissions/" + submissionId;
        api.put(graded + "/grade", student.token(), "{\"score\":10,\"comment\":\"\"}")
                .andExpect(status().isForbidden());
        api.put(graded + "/grade", teacher.token(), "{\"score\":7,\"comment\":\"Khá\"}")
                .andExpect(status().isNoContent());
        api.put(graded + "/grade", teacher.token(), "{\"score\":9,\"comment\":\"Nhầm\"}")
                .andExpect(status().isNoContent());
        api.post(graded + "/grade/undo", teacher.token(), null).andExpect(status().isNoContent());

        api.get(assignment + "/submission", student.token())
                .andExpect(jsonPath("$.score").value(7))
                .andExpect(jsonPath("$.comment").value("Khá"))
                .andExpect(jsonPath("$.history").doesNotExist());
        api.get(graded, teacher.token()).andExpect(jsonPath("$.history.length()").value(3));
        api.put(assignment + "/submission", student.token(), submission(file)).andExpect(status().isConflict());
    }

    @Test
    void maxScoreCannotDropBelowAGradeAlreadyGiven() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        var student = api.newStudent();
        api.post(base + "/enrollments", student.token(), null).andExpect(status().isCreated());
        var due = Instant.now().plusSeconds(3600);
        String assignmentId = ApiTestClient.read(api.post(base + "/assignments", teacher.token(),
                draft(100, due)), "$.id");
        var assignment = "/api/v1/assignments/" + assignmentId;
        api.put(assignment + "/submission", student.token(), "{\"text\":\"Bài làm\",\"files\":[]}")
                .andExpect(status().isNoContent());
        String submissionId = ApiTestClient.read(api.get(assignment + "/submissions", teacher.token()),
                "$.items[0].id");
        var graded = "/api/v1/submissions/" + submissionId;
        api.put(graded + "/grade", teacher.token(), "{\"score\":80,\"comment\":\"\"}")
                .andExpect(status().isNoContent());

        api.put(assignment, teacher.token(), draft(50, due))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("max_score_below_grade"));
        api.put(assignment, teacher.token(), draft(80, due)).andExpect(status().isNoContent());

        // Hoàn tác về chưa chấm thì không còn điểm nào chặn
        api.post(graded + "/grade/undo", teacher.token(), null).andExpect(status().isNoContent());
        api.put(assignment, teacher.token(), draft(50, due)).andExpect(status().isNoContent());
    }

    private static String draft(int maxScore, Instant dueAt) {
        return "{\"title\":\"Tiểu luận\",\"instructions\":\"x\",\"maxScore\":" + maxScore
                + ",\"dueAt\":\"" + dueAt + "\"}";
    }

    @Test
    void staffSeeEveryStudentIncludingThoseWhoHaveNotSubmitted() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        var submitted = api.newStudent();
        var late = api.newStudent();
        var leaver = api.newStudent();
        var assistant = api.newStudent();
        for (var learner : new ApiTestClient.TestUser[]{submitted, late, leaver}) {
            api.post(base + "/enrollments", learner.token(), null).andExpect(status().isCreated());
        }
        api.put(base + "/members", teacher.token(), "{\"email\":\"" + assistant.email() + "\",\"role\":\"ASSISTANT\"}")
                .andExpect(status().isNoContent());
        String leaverEnrollment = ApiTestClient.read(api.get("/api/v1/enrollments", leaver.token()), "$.items[0].enrollmentId");
        api.delete("/api/v1/enrollments/" + leaverEnrollment, leaver.token()).andExpect(status().isNoContent());
        var due = Instant.now().plusSeconds(3600);
        String assignmentId = ApiTestClient.read(api.post(base + "/assignments", teacher.token(), draft(10, due)), "$.id");
        var assignment = "/api/v1/assignments/" + assignmentId;
        api.put(assignment + "/submission", submitted.token(), "{\"text\":\"Bài\",\"files\":[]}")
                .andExpect(status().isNoContent());
        // Cắt phần lẻ giây để so khớp chuỗi thời gian trả về
        var extended = due.plusSeconds(86_400).truncatedTo(ChronoUnit.SECONDS);
        api.put(assignment + "/extensions/" + late.id(), teacher.token(), "{\"dueAt\":\"" + extended + "\"}")
                .andExpect(status().isNoContent());

        api.get(assignment + "/students", submitted.token()).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("not_course_staff"));
        api.get(assignment + "/students", assistant.token())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.studentId == '" + submitted.id() + "')].submittedAt").isNotEmpty())
                .andExpect(jsonPath("$[?(@.studentId == '" + late.id() + "')].submittedAt").value((Object) null))
                .andExpect(jsonPath("$[?(@.studentId == '" + late.id() + "')].email").value(late.email()))
                .andExpect(jsonPath("$[?(@.studentId == '" + late.id() + "')].dueAt").value(extended.toString()));
    }

    @Test
    void anAssignmentCanBeDeletedOnlyBeforeAnySubmission() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        var student = api.newStudent();
        api.post(base + "/enrollments", student.token(), null).andExpect(status().isCreated());
        var due = Instant.now().plusSeconds(3600);
        String used = ApiTestClient.read(api.post(base + "/assignments", teacher.token(), draft(10, due)), "$.id");
        String unused = ApiTestClient.read(api.post(base + "/assignments", teacher.token(), draft(10, due)), "$.id");
        api.put("/api/v1/assignments/" + used + "/submission", student.token(), "{\"text\":\"Bài\",\"files\":[]}")
                .andExpect(status().isNoContent());

        api.delete("/api/v1/assignments/" + used, teacher.token()).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("assignment_has_submissions"));
        api.delete("/api/v1/assignments/" + unused, student.token()).andExpect(status().isForbidden());
        api.delete("/api/v1/assignments/" + unused, teacher.token()).andExpect(status().isNoContent());

        api.get(base + "/assignments", teacher.token()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void anExtensionLetsOneStudentSubmitAfterTheDeadline() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        var student = api.newStudent();
        api.post(base + "/enrollments", student.token(), null).andExpect(status().isCreated());
        String assignmentId = ApiTestClient.read(api.post(base + "/assignments", teacher.token(),
                "{\"title\":\"Trễ\",\"instructions\":\"x\",\"maxScore\":10,\"dueAt\":\""
                        + Instant.now().plusSeconds(3600) + "\"}"), "$.id");
        var assignment = "/api/v1/assignments/" + assignmentId;
        jdbc.update("update assignments set due_at = now() - interval '1 hour' where id = ?",
                UUID.fromString(assignmentId));
        var answer = "{\"text\":\"Nộp muộn\",\"files\":[]}";

        api.put(assignment + "/submission", student.token(), answer)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("deadline_passed"));
        api.put(assignment + "/extensions/" + student.id(), teacher.token(),
                        "{\"dueAt\":\"" + Instant.now().plusSeconds(3600) + "\"}")
                .andExpect(status().isNoContent());
        api.put(assignment + "/submission", student.token(), answer).andExpect(status().isNoContent());
    }
}
