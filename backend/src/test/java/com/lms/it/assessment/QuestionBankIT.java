package com.lms.it.assessment;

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
class QuestionBankIT {

    @Autowired WebApplicationContext context;

    private static String body(String topic, String difficulty, String text) {
        return """
                {"topic":"%s","difficulty":"%s","type":"SINGLE_CHOICE","text":"%s",
                 "options":[{"text":"A","correct":true},{"text":"B","correct":false}]}"""
                .formatted(topic, difficulty, text);
    }

    @Test
    void topicsAreCountedByDifficultyForTheQuizMatrix() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var questions = "/api/v1/courses/" + course.courseId() + "/questions";
        for (var level : new String[]{"EASY", "EASY", "HARD"}) {
            api.post(questions, teacher.token(), """
                    {"topic":"MVC","difficulty":"%s","type":"SHORT_ANSWER","text":"Viết tắt?",
                     "acceptedAnswers":["x"]}""".formatted(level)).andExpect(status().isCreated());
        }

        api.get(questions + "/topics", api.newInstructor().token()).andExpect(status().isForbidden());
        api.get(questions + "/topics", teacher.token())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.difficulty == 'EASY')].available").value(2))
                .andExpect(jsonPath("$[?(@.difficulty == 'HARD')].available").value(1))
                .andExpect(jsonPath("$[0].topic").value("MVC"));
    }

    @Test
    void instructorsManageTheBankAndStudentsNeverSeeIt() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId() + "/questions";
        var student = api.newStudent();
        api.post("/api/v1/courses/" + course.courseId() + "/enrollments", student.token(), null)
                .andExpect(status().isCreated());
        var assistant = api.newStudent();
        api.put("/api/v1/courses/" + course.courseId() + "/members", teacher.token(),
                        "{\"email\":\"" + assistant.email() + "\",\"role\":\"ASSISTANT\"}")
                .andExpect(status().is2xxSuccessful());

        var created = api.post(base, teacher.token(), body("Pattern", "EASY", "Câu 1"))
                .andExpect(status().isCreated());
        String id = ApiTestClient.read(created, "$.id");
        api.post(base, teacher.token(), body("Kiến trúc", "HARD", "Câu 2")).andExpect(status().isCreated());

        api.get(base, student.token()).andExpect(status().isForbidden());
        api.post(base, assistant.token(), body("X", "EASY", "Câu 3")).andExpect(status().isForbidden());
        // Ngân hàng có đáp án nên trợ giảng không được xem
        api.get(base, assistant.token()).andExpect(status().isForbidden());
        api.get(base, teacher.token()).andExpect(jsonPath("$.total").value(2));
        api.get(base + "?topic=Pattern&difficulty=EASY", teacher.token())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].text").value("Câu 1"))
                .andExpect(jsonPath("$.items[0].options[0].correct").value(true));

        api.put(base + "/" + id, teacher.token(), body("Pattern", "MEDIUM", "Câu 1 sửa"))
                .andExpect(status().isNoContent());
        api.get(base + "?difficulty=MEDIUM", teacher.token())
                .andExpect(jsonPath("$.items[0].text").value("Câu 1 sửa"));
        api.post(base, teacher.token(), body("", "EASY", "Thiếu chủ đề"))
                .andExpect(status().isUnprocessableContent());

        // Giảng viên khóa khác không được đụng vào câu hỏi này, kể cả qua URL khóa của họ
        var stranger = api.newInstructor();
        var otherCourse = CourseFixture.published(api, stranger, 1);
        api.delete(base + "/" + id, stranger.token()).andExpect(status().isForbidden());
        api.delete("/api/v1/courses/" + otherCourse.courseId() + "/questions/" + id, stranger.token())
                .andExpect(status().isNotFound());

        api.delete(base + "/" + id, teacher.token()).andExpect(status().isNoContent());
        api.get(base, teacher.token()).andExpect(jsonPath("$.total").value(1));
    }
}
