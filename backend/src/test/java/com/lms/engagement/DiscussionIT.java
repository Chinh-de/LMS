package com.lms.engagement;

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
class DiscussionIT {

    @Autowired WebApplicationContext context;

    @Test
    void enrolledStudentsAndStaffDiscussAnOpenLesson() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newUser(false);
        var course = CourseFixture.published(api, teacher, 2);
        var student = api.newUser(false);
        var classmate = api.newUser(false);
        var outsider = api.newUser(false);
        var base = "/api/v1/courses/" + course.courseId();
        for (var learner : new ApiTestClient.TestUser[]{student, classmate}) {
            api.post(base + "/enrollments", learner.token(), null).andExpect(status().isCreated());
        }
        var first = base + "/lessons/" + course.lessonIds().get(0) + "/questions-and-answers";
        var locked = base + "/lessons/" + course.lessonIds().get(1) + "/questions-and-answers";

        api.get(first, outsider.token()).andExpect(status().isForbidden());
        api.post(locked, student.token(), "{\"body\":\"hỏi\"}").andExpect(status().isForbidden());
        api.get(locked, teacher.token()).andExpect(status().isOk());
        api.post(first, student.token(), "{\"body\":\"  \"}").andExpect(status().is4xxClientError());

        String questionId = ApiTestClient.read(api.post(first, student.token(),
                "{\"body\":\"Port khác adapter thế nào?\"}").andExpect(status().isCreated()), "$.id");
        String replyId = ApiTestClient.read(api.post(first, teacher.token(),
                        "{\"body\":\"Port là interface.\",\"parentId\":\"" + questionId + "\"}")
                .andExpect(status().isCreated()), "$.id");
        // Chỉ một tầng trả lời
        api.post(first, student.token(), "{\"body\":\"x\",\"parentId\":\"" + replyId + "\"}")
                .andExpect(status().isUnprocessableContent());

        api.get(first, classmate.token())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].body").value("Port khác adapter thế nào?"))
                .andExpect(jsonPath("$.items[0].fromStaff").value(false))
                .andExpect(jsonPath("$.items[0].authorName").isNotEmpty())
                .andExpect(jsonPath("$.items[0].authorEmail").doesNotExist())
                .andExpect(jsonPath("$.items[0].replies[0].fromStaff").value(true));

        var post = base + "/questions-and-answers/";
        api.delete(post + questionId, classmate.token()).andExpect(status().isForbidden());
        api.delete(post + questionId, student.token()).andExpect(status().isNoContent());
        // Câu hỏi đã xóa vẫn giữ chỗ để câu trả lời không mất ngữ cảnh
        api.get(first, classmate.token())
                .andExpect(jsonPath("$.items[0].deleted").value(true))
                .andExpect(jsonPath("$.items[0].body").value(""))
                .andExpect(jsonPath("$.items[0].replies.length()").value(1));
        api.delete(post + replyId, teacher.token()).andExpect(status().isNoContent());
    }
}
