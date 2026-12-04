package com.lms.it.assessment;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Phần tử lồng trong request và response: dữ liệu sai bị từ chối ra sao, JSON trả về có hình gì. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class NestedPayloadIT {

    @Autowired WebApplicationContext context;

    @Test
    void invalidNestedItemsAreRejectedWhileReadingTheRequest() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        var outsider = api.newStudent();

        // Người ngoài vẫn nhận lỗi dữ liệu, vì request bị từ chối trước khi tới use case
        var badMatrix = """
                {"title":"x","matrix":[{"topic":" ","difficulty":"EASY","count":1}],"durationMinutes":10,
                 "maxAttempts":1,"passPercent":50,"scoringMode":"ALL_OR_NOTHING","gradePolicy":"HIGHEST"}""";
        api.post(base + "/quizzes", outsider.token(), badMatrix).andExpect(status().isBadRequest());
        api.put("/api/v1/assignments/" + UUID.randomUUID() + "/submission", outsider.token(),
                        "{\"text\":\"x\",\"files\":[{\"assetId\":\"" + UUID.randomUUID() + "\",\"name\":\"\"}]}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void nestedItemsKeepTheirJsonShape() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        api.post(base + "/questions", teacher.token(), """
                {"topic":"MVC","difficulty":"EASY","type":"SINGLE_CHOICE","text":"Chọn?",
                 "options":[{"text":"đúng","correct":true},{"text":"sai","correct":false}]}""")
                .andExpect(status().isCreated());
        api.get(base + "/questions", teacher.token())
                .andExpect(jsonPath("$.items[0].difficulty").value("EASY"))
                .andExpect(jsonPath("$.items[0].options[0].text").value("đúng"))
                .andExpect(jsonPath("$.items[0].options[0].correct").value(true));
        String quizId = ApiTestClient.read(api.post(base + "/quizzes", teacher.token(), """
                {"title":"Q","matrix":[{"topic":" MVC ","difficulty":"EASY","count":1}],"durationMinutes":10,
                 "maxAttempts":1,"passPercent":50,"scoringMode":"PARTIAL","gradePolicy":"LATEST"}""")
                .andExpect(status().isCreated()), "$.id");
        api.get(base + "/quizzes", teacher.token())
                .andExpect(jsonPath("$[0].matrix[0].topic").value("MVC"))
                .andExpect(jsonPath("$[0].matrix[0].difficulty").value("EASY"))
                .andExpect(jsonPath("$[0].matrix[0].count").value(1))
                .andExpect(jsonPath("$[0].scoringMode").value("PARTIAL"));
        String sectionId = ApiTestClient.read(api.get(base, teacher.token()), "$.sections[0].id");
        api.post(base + "/sections/" + sectionId + "/lessons", teacher.token(),
                        "{\"title\":\"Kiểm tra\",\"type\":\"QUIZ\",\"data\":{\"quizId\":\"" + quizId + "\"}}")
                .andExpect(status().isCreated());
        var student = api.newStudent();
        String enrollmentId = ApiTestClient.read(api.post(base + "/enrollments", student.token(), null)
                .andExpect(status().isCreated()), "$.id");
        api.post("/api/v1/enrollments/" + enrollmentId + "/lessons/" + course.lessonIds().getFirst()
                + "/completion", student.token(), null).andExpect(status().isOk());

        var started = api.post(base + "/quizzes/" + quizId + "/attempts", student.token(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].type").value("SINGLE_CHOICE"))
                .andExpect(jsonPath("$.questions[0].options.length()").value(2));
        String attemptId = ApiTestClient.read(started, "$.attemptId");
        String questionId = ApiTestClient.read(started, "$.questions[0].questionId");
        var answersPath = "/api/v1/attempts/" + attemptId + "/answers";
        // Phần tử null được giữ lại khi đổi kiểu, nên use case vẫn từ chối bằng mã lỗi của nó
        api.put(answersPath, student.token(), "{\"revision\":1,\"answers\":{\"" + questionId + "\":null}}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("invalid_answer"));
        api.put("/api/v1/assignments/" + UUID.randomUUID() + "/submission", student.token(),
                        "{\"text\":\"x\",\"files\":[null]}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("assignment_not_found"));
        api.put("/api/v1/attempts/" + attemptId + "/answers", student.token(),
                        "{\"revision\":1,\"answers\":{\"" + questionId + "\":{\"selected\":[1,0,1]}}}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answers." + questionId + ".selected.length()").value(2))
                .andExpect(jsonPath("$.answers." + questionId + ".selected[0]").value(0))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"text\":null")));

        String assignmentId = ApiTestClient.read(api.post(base + "/assignments", teacher.token(),
                "{\"title\":\"A\",\"instructions\":\"x\",\"maxScore\":10,\"dueAt\":\""
                        + Instant.now().plusSeconds(3600) + "\"}"), "$.id");
        api.put("/api/v1/assignments/" + assignmentId + "/submission", student.token(),
                "{\"text\":\"bài\",\"files\":[]}").andExpect(status().isNoContent());
        var page = api.get("/api/v1/assignments/" + assignmentId + "/submissions", teacher.token());
        String submissionId = ApiTestClient.read(page, "$.items[0].id");
        api.put("/api/v1/submissions/" + submissionId + "/grade", teacher.token(),
                "{\"score\":7,\"comment\":\"Khá\"}").andExpect(status().isNoContent());
        api.get("/api/v1/submissions/" + submissionId, teacher.token())
                .andExpect(jsonPath("$.history[0].score").value(7))
                .andExpect(jsonPath("$.history[0].comment").value("Khá"))
                .andExpect(jsonPath("$.history[0].graderId").value(teacher.id().toString()))
                .andExpect(jsonPath("$.history[0].at").isNotEmpty())
                .andExpect(jsonPath("$.history[0].undo").value(false));
        api.get("/api/v1/teaching/submissions?courseId=" + course.courseId(), teacher.token())
                .andExpect(jsonPath("$.items[0].history[0].score").value(7));
    }
}
