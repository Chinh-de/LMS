package com.lms.it.assessment;

import com.lms.TestcontainersConfiguration;
import com.lms.application.usecase.assessment.ManageQuizzes;
import com.lms.application.usecase.assessment.TakeQuiz;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class QuizAttemptIT {

    @Autowired WebApplicationContext context;
    @Autowired TakeQuiz attemptUseCases;
    @Autowired JdbcTemplate jdbc;
    @Autowired ManageQuizzes quizzes;

    /** Khóa có hai bài: bài kiểm tra (một câu điền "MVC") rồi một bài đọc. */
    private record Setup(ApiTestClient api, ApiTestClient.TestUser teacher, ApiTestClient.TestUser student,
                         String courseId, String quizId, String quizLessonId, String enrollmentId) {

        String startPath() {
            return "/api/v1/courses/" + courseId + "/quizzes/" + quizId + "/attempts";
        }
    }

    private static String quizBody(int count, int maxAttempts) {
        return quizBody(count, maxAttempts, 100);
    }

    private static String quizBody(int count, int maxAttempts, int passPercent) {
        return """
                {"title":"Giữa kỳ","matrix":[{"topic":"MVC","difficulty":"EASY","count":%d}],
                 "durationMinutes":10,"maxAttempts":%d,"passPercent":%d,
                 "scoringMode":"ALL_OR_NOTHING","gradePolicy":"HIGHEST"}""".formatted(count, maxAttempts, passPercent);
    }

    private Setup setup(int maxAttempts) throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        api.post(base + "/questions", teacher.token(), """
                {"topic":"MVC","difficulty":"EASY","type":"SHORT_ANSWER","text":"Viết tắt?",
                 "acceptedAnswers":["dap-an-bi-mat"]}""").andExpect(status().isCreated());
        api.post(base + "/quizzes", teacher.token(), quizBody(2, maxAttempts))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("not_enough_questions"));
        String quizId = ApiTestClient.read(api.post(base + "/quizzes", teacher.token(),
                quizBody(1, maxAttempts)).andExpect(status().isCreated()), "$.id");
        String sectionId = ApiTestClient.read(api.get(base, teacher.token()), "$.sections[0].id");
        String quizLessonId = ApiTestClient.read(api.post(base + "/sections/" + sectionId + "/lessons",
                teacher.token(), "{\"title\":\"Kiểm tra\",\"type\":\"QUIZ\",\"data\":{\"quizId\":\""
                        + quizId + "\"}}").andExpect(status().isCreated()), "$.id");
        var student = api.newStudent();
        String enrollmentId = ApiTestClient.read(api.post(base + "/enrollments", student.token(), null)
                .andExpect(status().isCreated()), "$.id");
        var setup = new Setup(api, teacher, student, course.courseId(), quizId, quizLessonId, enrollmentId);
        // Bài kiểm tra là bài thứ hai: chưa học bài đầu thì chưa được làm
        api.post(setup.startPath(), student.token(), null).andExpect(status().isForbidden());
        api.post("/api/v1/enrollments/" + enrollmentId + "/lessons/" + course.lessonIds().getFirst()
                + "/completion", student.token(), null).andExpect(status().isOk());
        return setup;
    }

    private static String answers(int revision, String questionId, String text) {
        return "{\"revision\":" + revision + ",\"answers\":{\"" + questionId
                + "\":{\"text\":\"" + text + "\"}}}";
    }

    @Test
    void takingAQuizNeverRevealsAnswersAndPassingCompletesTheLesson() throws Exception {
        var s = setup(2);
        var api = s.api();
        var token = s.student().token();
        api.post("/api/v1/enrollments/" + s.enrollmentId() + "/lessons/" + s.quizLessonId() + "/completion",
                token, null).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("quiz_not_passed"));

        var started = api.post(s.startPath(), token, null).andExpect(status().isOk());
        String attemptId = ApiTestClient.read(started, "$.attemptId");
        String questionId = ApiTestClient.read(started, "$.questions[0].questionId");
        var startedBody = started.andReturn().getResponse().getContentAsString();
        assertThat(startedBody).doesNotContain("dap-an-bi-mat", "correct", "acceptedAnswers");
        // Bấm làm bài lần nữa trả về đúng lượt đang dở
        api.post(s.startPath(), token, null).andExpect(jsonPath("$.attemptId").value(attemptId));

        var attempt = "/api/v1/attempts/" + attemptId;
        api.put(attempt + "/answers", token, answers(2, questionId, "Dap-An-Bi-Mat"))
                .andExpect(status().isOk());
        api.put(attempt + "/answers", token, answers(1, questionId, "cũ đến muộn"))
                .andExpect(jsonPath("$.revision").value(2))
                .andExpect(jsonPath("$.answers." + questionId + ".text").value("Dap-An-Bi-Mat"));
        api.get(attempt, api.newStudent().token()).andExpect(status().isForbidden());

        api.post(attempt + "/submission", token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.scorePercent").value(100));
        var again = api.post(attempt + "/submission", token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.scorePercent").value(100));
        assertThat(again.andReturn().getResponse().getContentAsString()).doesNotContain("acceptedAnswers");
        api.put(attempt + "/answers", token, answers(3, questionId, "x")).andExpect(status().isConflict());

        var history = api.get("/api/v1/attempts/mine", token)
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].quizTitle").value("Giữa kỳ"))
                .andExpect(jsonPath("$.items[0].scorePercent").value(100))
                .andExpect(jsonPath("$.items[0].passed").value(true));
        assertThat(history.andReturn().getResponse().getContentAsString()).doesNotContain("dap-an-bi-mat");
        api.get("/api/v1/attempts/mine", api.newStudent().token()).andExpect(jsonPath("$.total").value(0));

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                api.get("/api/v1/courses/" + s.courseId() + "/learning", token)
                        .andExpect(jsonPath("$.completed").value(true)));
    }

    @Test
    void aQuizPassedEarlierCompletesALessonAddedLater() throws Exception {
        var s = setup(2);
        var api = s.api();
        var base = "/api/v1/courses/" + s.courseId();
        String sectionId = ApiTestClient.read(api.get(base, s.teacher().token()), "$.sections[0].id");
        // Thêm một bài đọc để học viên chưa xong cả khóa sau khi đạt bài kiểm tra
        api.post(base + "/sections/" + sectionId + "/lessons", s.teacher().token(),
                "{\"title\":\"Đọc thêm\",\"type\":\"ARTICLE\",\"data\":{\"markdown\":\"x\"}}")
                .andExpect(status().isCreated());
        takeOnce(s, "dap-an-bi-mat");
        awaitCompleted(s, s.quizLessonId());

        String reused = ApiTestClient.read(api.post(base + "/sections/" + sectionId + "/lessons",
                s.teacher().token(), "{\"title\":\"Ôn lại\",\"type\":\"QUIZ\",\"data\":{\"quizId\":\""
                        + s.quizId() + "\"}}").andExpect(status().isCreated()), "$.id");

        awaitCompleted(s, reused);
    }

    @Test
    void loweringThePassMarkCompletesTheQuizLesson() throws Exception {
        var s = setup(2);
        takeOnce(s, "sai");

        s.api().put("/api/v1/courses/" + s.courseId() + "/quizzes/" + s.quizId(), s.teacher().token(),
                quizBody(1, 2, 0)).andExpect(status().isNoContent());

        awaitCompleted(s, s.quizLessonId());
    }

    private static void awaitCompleted(Setup s, String lessonId) {
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                s.api().get("/api/v1/courses/" + s.courseId() + "/learning", s.student().token())
                        .andExpect(jsonPath("$.lessons[?(@.lessonId == '" + lessonId + "')].completed")
                                .value(true)));
    }

    @Test
    void aStudentSeesTheQuizRulesAndTheirStandingBeforeStarting() throws Exception {
        var s = setup(1);
        var api = s.api();
        var summary = "/api/v1/courses/" + s.courseId() + "/quizzes/" + s.quizId() + "/summary";
        api.get(summary, api.newStudent().token()).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("quiz_not_available"));
        api.get(summary, s.student().token())
                .andExpect(jsonPath("$.title").value("Giữa kỳ"))
                .andExpect(jsonPath("$.durationMinutes").value(10))
                .andExpect(jsonPath("$.questionCount").value(1))
                .andExpect(jsonPath("$.passPercent").value(100))
                .andExpect(jsonPath("$.attemptsAllowed").value(1))
                .andExpect(jsonPath("$.attemptsUsed").value(0))
                .andExpect(jsonPath("$.grade").value((Object) null))
                .andExpect(jsonPath("$.inProgress").value(false));

        takeOnce(s, "sai");
        api.put("/api/v1/courses/" + s.courseId() + "/quizzes/" + s.quizId() + "/extra-attempts",
                s.teacher().token(), extra(s.student().email(), 1)).andExpect(status().isNoContent());

        var after = api.get(summary, s.student().token())
                .andExpect(jsonPath("$.attemptsAllowed").value(2))
                .andExpect(jsonPath("$.attemptsUsed").value(1))
                .andExpect(jsonPath("$.grade").value(0))
                .andExpect(jsonPath("$.passed").value(false));
        assertThat(after.andReturn().getResponse().getContentAsString()).doesNotContain("dap-an-bi-mat");
    }

    @Test
    void staffSeeEachStudentsResultIncludingExtraAttempts() throws Exception {
        var s = setup(1);
        var api = s.api();
        var results = "/api/v1/courses/" + s.courseId() + "/quizzes/" + s.quizId() + "/results";
        takeOnce(s, "sai");
        api.put("/api/v1/courses/" + s.courseId() + "/quizzes/" + s.quizId() + "/extra-attempts",
                s.teacher().token(), extra(s.student().email(), 1)).andExpect(status().isNoContent());

        api.get(results, api.newInstructor().token()).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("not_course_staff"));
        api.get(results, s.teacher().token())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value(s.student().email()))
                .andExpect(jsonPath("$[0].attemptsUsed").value(1))
                .andExpect(jsonPath("$[0].attemptsAllowed").value(2))
                .andExpect(jsonPath("$[0].grade").value(0))
                .andExpect(jsonPath("$[0].passed").value(false));
    }

    @Test
    void aQuizCanBeDeletedOnlyWhenNoLessonOrAttemptUsesIt() throws Exception {
        var s = setup(1);
        var api = s.api();
        var base = "/api/v1/courses/" + s.courseId();
        var quiz = base + "/quizzes/" + s.quizId();
        String unused = ApiTestClient.read(api.post(base + "/quizzes", s.teacher().token(), quizBody(1, 1))
                .andExpect(status().isCreated()), "$.id");

        takeOnce(s);
        api.delete(quiz, s.teacher().token()).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("quiz_in_use"));
        api.delete(base + "/lessons/" + s.quizLessonId(), s.teacher().token()).andExpect(status().isNoContent());
        api.delete(quiz, s.teacher().token()).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("quiz_has_attempts"));

        api.delete(base + "/quizzes/" + unused, api.newInstructor().token()).andExpect(status().isForbidden());
        api.delete(base + "/quizzes/" + unused, s.teacher().token()).andExpect(status().isNoContent());
        api.get(base + "/quizzes", s.teacher().token()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void theSummaryCountsAnAttemptWhoseTimeRanOutAsSubmitted() throws Exception {
        var s = setup(1);
        String attemptId = ApiTestClient.read(s.api().post(s.startPath(), s.student().token(), null), "$.attemptId");
        jdbc.update("update attempts set deadline = now() - interval '1 minute' where id = ?", UUID.fromString(attemptId));

        s.api().get("/api/v1/courses/" + s.courseId() + "/quizzes/" + s.quizId() + "/summary", s.student().token())
                .andExpect(jsonPath("$.inProgress").value(false))
                .andExpect(jsonPath("$.attemptsUsed").value(1))
                .andExpect(jsonPath("$.grade").value(0));
    }

    @Test
    void loweringThePassMarkAlsoCompletesLessonsInACopiedCourse() throws Exception {
        var s = setup(2);
        var api = s.api();
        String copyId = ApiTestClient.read(api.post("/api/v1/courses/" + s.courseId() + "/copy", s.teacher().token(), null)
                .andExpect(status().isCreated()), "$.id");
        var copy = "/api/v1/courses/" + copyId;
        api.post(copy + "/publish", s.teacher().token(), null).andExpect(status().isNoContent());
        var learner = api.newStudent();
        String enrollmentId = ApiTestClient.read(api.post(copy + "/enrollments", learner.token(), null), "$.id");
        String firstLesson = ApiTestClient.read(api.get(copy + "/learning", learner.token()), "$.lessons[0].lessonId");
        String quizLesson = ApiTestClient.read(api.get(copy + "/learning", learner.token()), "$.lessons[1].lessonId");
        api.post("/api/v1/enrollments/" + enrollmentId + "/lessons/" + firstLesson + "/completion", learner.token(), null)
                .andExpect(status().isOk());
        var started = api.post(copy + "/quizzes/" + s.quizId() + "/attempts", learner.token(), null).andExpect(status().isOk());
        String attemptId = ApiTestClient.read(started, "$.attemptId");
        String questionId = ApiTestClient.read(started, "$.questions[0].questionId");
        api.post("/api/v1/attempts/" + attemptId + "/submission", learner.token(), answers(1, questionId, "sai"))
                .andExpect(status().isOk());

        api.put("/api/v1/courses/" + s.courseId() + "/quizzes/" + s.quizId(), s.teacher().token(), quizBody(1, 2, 0))
                .andExpect(status().isNoContent());

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> api.get(copy + "/learning", learner.token())
                .andExpect(jsonPath("$.lessons[?(@.lessonId == '" + quizLesson + "')].completed").value(true)));
    }

    @Test
    void aQuizCanOnlyBeStartedWhileItIsOpen() throws Exception {
        var s = setup(2);
        var api = s.api();
        var quiz = "/api/v1/courses/" + s.courseId() + "/quizzes/" + s.quizId();
        var window = """
                {"title":"Giữa kỳ","matrix":[{"topic":"MVC","difficulty":"EASY","count":1}],
                 "durationMinutes":10,"maxAttempts":2,"passPercent":100,
                 "scoringMode":"ALL_OR_NOTHING","gradePolicy":"HIGHEST","opensAt":"%s","closesAt":"%s"}""";
        var now = java.time.Instant.now();
        api.put(quiz, s.teacher().token(), window.formatted(now.plusSeconds(3600), now.plusSeconds(7200)))
                .andExpect(status().isNoContent());
        api.post(s.startPath(), s.student().token(), null).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("quiz_not_open"));
        api.get(quiz + "/summary", s.student().token()).andExpect(jsonPath("$.opensAt").isNotEmpty());

        // Còn 2 phút là đóng: lượt mới chỉ được làm đến giờ đóng dù bài cho 10 phút
        var closes = now.plusSeconds(120);
        api.put(quiz, s.teacher().token(), window.formatted(now.minusSeconds(60), closes)).andExpect(status().isNoContent());
        String deadline = ApiTestClient.read(api.post(s.startPath(), s.student().token(), null)
                .andExpect(status().isOk()), "$.deadline");
        assertThat(java.time.Instant.parse(deadline)).isBeforeOrEqualTo(closes);
    }

    @Test
    void grantsSentAtTheSameTimeAreAllCounted() throws Exception {
        var s = setup(1);
        var together = new CyclicBarrier(4);
        var pool = Executors.newFixedThreadPool(4);
        try {
            var grants = IntStream.range(0, 4)
                    .mapToObj(i -> CompletableFuture.runAsync(() -> {
                        try {
                            together.await(10, TimeUnit.SECONDS);
                        } catch (Exception e) {
                            throw new IllegalStateException(e);
                        }
                        quizzes.grantAttempts(s.teacher().id(), UUID.fromString(s.courseId()),
                                UUID.fromString(s.quizId()), s.student().email(), 1);
                    }, pool))
                    .toArray(CompletableFuture[]::new);
            CompletableFuture.allOf(grants).get(30, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }

        s.api().get("/api/v1/courses/" + s.courseId() + "/quizzes/" + s.quizId() + "/summary", s.student().token())
                .andExpect(jsonPath("$.attemptsAllowed").value(5));
    }

    @Test
    void anInstructorGrantsOneStudentExtraAttempts() throws Exception {
        var s = setup(1);
        var api = s.api();
        var grant = "/api/v1/courses/" + s.courseId() + "/quizzes/" + s.quizId() + "/extra-attempts";
        takeOnce(s);
        api.post(s.startPath(), s.student().token(), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("no_attempts_left"));

        var otherTeacher = api.newInstructor();
        api.put(grant, otherTeacher.token(), extra(s.student().email(), 1)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("not_instructor"));
        api.put(grant, s.teacher().token(), extra(api.newStudent().email(), 1))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("not_a_student"));
        for (int invalid : new int[]{0, 21}) {
            api.put(grant, s.teacher().token(), extra(s.student().email(), invalid))
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.code").value("invalid_extra_attempts"));
        }

        api.put(grant, s.teacher().token(), extra(s.student().email(), 1)).andExpect(status().isNoContent());
        // Lần cấp sau cộng thêm, không ghi đè lần trước
        api.put(grant, s.teacher().token(), extra(s.student().email(), 1)).andExpect(status().isNoContent());
        api.get("/api/v1/courses/" + s.courseId() + "/quizzes/" + s.quizId() + "/summary", s.student().token())
                .andExpect(jsonPath("$.attemptsAllowed").value(3));
        api.put(grant, s.teacher().token(), extra(s.student().email(), 19))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("invalid_extra_attempts"));
        // Số rất lớn không được làm tràn số rồi thành tổng âm
        api.put(grant, s.teacher().token(), extra(s.student().email(), Integer.MAX_VALUE))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("invalid_extra_attempts"));
        takeOnce(s);
        takeOnce(s);
        api.post(s.startPath(), s.student().token(), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("no_attempts_left"));
    }

    private static String extra(String email, int extra) {
        return "{\"email\":\"" + email + "\",\"extra\":" + extra + "}";
    }

    /** Làm một lượt và nộp với câu trả lời sai. */
    private static void takeOnce(Setup s) throws Exception {
        takeOnce(s, "sai");
    }

    private static void takeOnce(Setup s, String answer) throws Exception {
        var started = s.api().post(s.startPath(), s.student().token(), null).andExpect(status().is2xxSuccessful());
        String attemptId = ApiTestClient.read(started, "$.attemptId");
        String questionId = ApiTestClient.read(started, "$.questions[0].questionId");
        s.api().post("/api/v1/attempts/" + attemptId + "/submission", s.student().token(),
                answers(1, questionId, answer)).andExpect(status().isOk());
    }

    @Test
    void anExpiredAttemptIsSubmittedByTheJobAndCountsTowardsTheLimit() throws Exception {
        var s = setup(1);
        var started = s.api().post(s.startPath(), s.student().token(), null);
        String attemptId = ApiTestClient.read(started, "$.attemptId");
        String questionId = ApiTestClient.read(started, "$.questions[0].questionId");
        jdbc.update("update attempts set deadline = now() - interval '1 minute' where id = ?",
                UUID.fromString(attemptId));

        s.api().put("/api/v1/attempts/" + attemptId + "/answers", s.student().token(),
                        answers(1, questionId, "dap-an-bi-mat"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("deadline_passed"));
        assertThat(attemptUseCases.submitExpired()).isGreaterThanOrEqualTo(1);

        s.api().get("/api/v1/attempts/" + attemptId, s.student().token())
                .andExpect(jsonPath("$.submittedAt").isNotEmpty())
                .andExpect(jsonPath("$.scorePercent").value(0));
        s.api().post(s.startPath(), s.student().token(), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("no_attempts_left"));
    }

    @Test
    void concurrentSubmissionsGradeTheAttemptOnce() throws Exception {
        var s = setup(1);
        var started = s.api().post(s.startPath(), s.student().token(), null);
        var attemptId = UUID.fromString(ApiTestClient.read(started, "$.attemptId"));
        var together = new CyclicBarrier(4);

        // Luồng riêng, đủ bốn luồng: commonPool chỉ có (số nhân - 1) luồng nên rào chắn bốn bên sẽ
        // đứng chờ mãi trên máy ít nhân như runner của CI
        var pool = Executors.newFixedThreadPool(4);
        try {
            var submissions = IntStream.range(0, 4)
                    .mapToObj(i -> CompletableFuture.runAsync(() -> {
                        try {
                            together.await(10, TimeUnit.SECONDS);
                        } catch (Exception e) {
                            throw new IllegalStateException(e);
                        }
                        attemptUseCases.submit(s.student().id(), attemptId, null, null);
                    }, pool))
                    .toArray(CompletableFuture[]::new);
            CompletableFuture.allOf(submissions).get(30, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }

        // Mỗi lần chấm phát một QuizGraded với eventId riêng; mỗi listener lưu một bản của cùng nội dung
        assertThat(jdbc.queryForObject("""
                select count(distinct serialized_event) from event_publication
                where event_type like '%QuizGraded' and serialized_event like ?""",
                Integer.class, "%" + s.quizId() + "%")).isEqualTo(1);
    }
}
