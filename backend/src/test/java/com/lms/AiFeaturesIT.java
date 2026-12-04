package com.lms;

import com.lms.support.ApiTestClient;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Chạy qua SDK thật tới một máy chủ giả, nên kiểm được cả dữ liệu gửi đi mà không tốn phí. */
@SpringBootTest(properties = "lms.ai.requests-per-hour=4")
@Import(TestcontainersConfiguration.class)
class AiFeaturesIT {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final List<String> SENT = new CopyOnWriteArrayList<>();
    private static final HttpServer PROVIDER = start();
    private static volatile String answer = "";
    private static volatile String stopReason = "end_turn";

    @Autowired WebApplicationContext context;

    private static HttpServer start() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/v1/messages", exchange -> {
                SENT.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                var body = JSON.writeValueAsBytes(Map.of(
                        "id", "msg_test", "type", "message", "role", "assistant", "model", "claude-opus-5-5",
                        "content", List.of(Map.of("type", "text", "text", answer)),
                        "stop_reason", stopReason,
                        "usage", Map.of("input_tokens", 1, "output_tokens", 1)));
                exchange.getResponseHeaders().add("content-type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException failed) {
            throw new IllegalStateException(failed);
        }
    }

    @DynamicPropertySource
    static void provider(DynamicPropertyRegistry registry) {
        registry.add("lms.ai.api-key", () -> "test-key");
        registry.add("lms.ai.base-url", () -> "http://127.0.0.1:" + PROVIDER.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        PROVIDER.stop(0);
    }

    @BeforeEach
    void reset() {
        SENT.clear();
        stopReason = "end_turn";
    }

    private record Course(String id, String lessonId, String enrollmentId, ApiTestClient.TestUser teacher,
                          ApiTestClient.TestUser student) {}

    private Course course(ApiTestClient api) throws Exception {
        var teacher = api.newInstructor();
        String id = ApiTestClient.read(api.post("/api/v1/courses", teacher.token(), "{\"title\":\"Khóa AI\"}"), "$.id");
        var base = "/api/v1/courses/" + id;
        String section = ApiTestClient.read(api.post(base + "/sections", teacher.token(), "{\"title\":\"C1\"}"), "$.id");
        String lesson = ApiTestClient.read(api.post(base + "/sections/" + section + "/lessons", teacher.token(),
                "{\"title\":\"Port\",\"type\":\"ARTICLE\",\"data\":{\"markdown\":\"Port là interface của ứng dụng.\"}}"),
                "$.id");
        api.post(base + "/publish", teacher.token(), null).andExpect(status().isNoContent());
        var student = api.newStudent();
        String enrollment = ApiTestClient.read(api.post(base + "/enrollments", student.token(), null), "$.id");
        return new Course(id, lesson, enrollment, teacher, student);
    }

    @Test
    void instructorsGetDraftsThatAreNotSavedAndStudentsCannotAsk() throws Exception {
        var api = new ApiTestClient(context);
        var course = course(api);
        var path = "/api/v1/courses/" + course.id() + "/question-drafts";
        var request = "{\"topic\":\"Kiến trúc\",\"difficulty\":\"EASY\",\"count\":2,"
                + "\"sourceText\":\"Port là interface của ứng dụng.\"}";
        answer = """
                {"questions":[
                  {"type":"SINGLE_CHOICE","text":"Port là gì?","options":[
                     {"text":"Interface","correct":true},{"text":"Bảng","correct":false}],"acceptedAnswers":[]},
                  {"type":"SINGLE_CHOICE","text":"Hỏng vì không có đáp án đúng","options":[
                     {"text":"A","correct":false},{"text":"B","correct":false}],"acceptedAnswers":[]}]}""";

        api.post(path, course.student().token(), request).andExpect(status().isForbidden());
        assertThat(SENT).isEmpty();
        api.post(path, course.teacher().token(), request)
                .andExpect(status().isOk())
                // Câu sai quy tắc nghiệp vụ bị loại trước khi tới giảng viên
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].text").value("Port là gì?"))
                .andExpect(jsonPath("$[0].topic").value("Kiến trúc"));
        assertThat(SENT.getFirst()).contains("claude-opus-5-5", "json_schema", "Port là interface");
        api.get("/api/v1/courses/" + course.id() + "/questions", course.teacher().token())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void summariesRespectLessonAccessAndQuotaAndRefusals() throws Exception {
        var api = new ApiTestClient(context);
        var course = course(api);
        var path = "/api/v1/courses/" + course.id() + "/learning/lessons/" + course.lessonId() + "/summary";
        answer = "- Port là interface.";

        api.post(path, api.newStudent().token(), null).andExpect(status().isForbidden());
        api.post(path, course.student().token(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("- Port là interface."));
        assertThat(SENT).hasSize(1);
        assertThat(SENT.getFirst()).doesNotContain(course.student().email());

        stopReason = "refusal";
        api.post(path, course.student().token(), null).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("ai_refused"));
        stopReason = "max_tokens";
        api.post(path, course.student().token(), null).andExpect(jsonPath("$.code").value("ai_incomplete"));
        stopReason = "end_turn";
        api.post(path, course.student().token(), null).andExpect(status().isOk());
        api.post(path, course.student().token(), null).andExpect(status().isTooManyRequests());
        api.get("/api/v1/ai/status", course.student().token()).andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void feedbackAndReportCommentarySendNoAnswerKeyAndNoStudentIdentity() throws Exception {
        var api = new ApiTestClient(context);
        var course = course(api);
        var base = "/api/v1/courses/" + course.id();
        api.post(base + "/questions", course.teacher().token(), """
                {"topic":"A","difficulty":"EASY","type":"SHORT_ANSWER","text":"Viết tắt MVC là gì?",
                 "acceptedAnswers":["dap-an-bi-mat"]}""").andExpect(status().isCreated());
        String quiz = ApiTestClient.read(api.post(base + "/quizzes", course.teacher().token(), """
                {"title":"Q","matrix":[{"topic":"A","difficulty":"EASY","count":1}],"durationMinutes":10,
                 "maxAttempts":1,"passPercent":50,"scoringMode":"ALL_OR_NOTHING","gradePolicy":"HIGHEST"}"""), "$.id");
        String section = ApiTestClient.read(api.get(base, course.teacher().token()), "$.sections[0].id");
        api.post(base + "/sections/" + section + "/lessons", course.teacher().token(),
                "{\"title\":\"KT\",\"type\":\"QUIZ\",\"data\":{\"quizId\":\"" + quiz + "\"}}");
        api.post("/api/v1/enrollments/" + course.enrollmentId() + "/lessons/" + course.lessonId() + "/completion",
                course.student().token(), null).andExpect(status().isOk());
        String attempt = ApiTestClient.read(api.post(base + "/quizzes/" + quiz + "/attempts",
                course.student().token(), null), "$.attemptId");
        var feedback = "/api/v1/attempts/" + attempt + "/feedback";
        answer = "Bạn nên ôn lại chủ đề này.";

        api.post(feedback, course.student().token(), null).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("attempt_not_submitted"));
        api.post("/api/v1/attempts/" + attempt + "/submission", course.student().token(), null)
                .andExpect(status().isOk());
        api.post(feedback, api.newStudent().token(), null).andExpect(status().isForbidden());
        api.post(feedback, course.student().token(), null)
                .andExpect(jsonPath("$.text").value("Bạn nên ôn lại chủ đề này."));
        assertThat(SENT.getLast()).contains("Viết tắt MVC là gì?")
                .doesNotContain("dap-an-bi-mat", course.student().email(), "Người dùng thử");

        api.post(base + "/report/commentary", course.student().token(), null).andExpect(status().isForbidden());
        api.post(base + "/report/commentary", course.teacher().token(), null).andExpect(status().isOk());
        assertThat(SENT.getLast()).doesNotContain(course.student().email(), "Người dùng thử");
    }
}
