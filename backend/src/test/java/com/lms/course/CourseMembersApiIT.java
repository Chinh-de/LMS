package com.lms.course;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CourseMembersApiIT {

    @Autowired WebApplicationContext context;

    private static String member(String email, String role) {
        return "{\"email\":\"" + email + "\",\"role\":\"" + role + "\"}";
    }

    @Test
    void instructorManagesAssistantsAndAccessFollows() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newUser(false);
        var assistant = api.newUser(false);
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();

        api.get(base, assistant.token()).andExpect(status().isForbidden());
        api.put(base + "/members", teacher.token(), member(assistant.email().toUpperCase(), "ASSISTANT"))
                .andExpect(status().isNoContent());
        api.get(base, assistant.token()).andExpect(status().isOk());
        api.get(base + "/members", assistant.token())
                .andExpect(jsonPath("$[*].email").value(hasItem(assistant.email())));
        api.put(base + "/members", assistant.token(), member(assistant.email(), "INSTRUCTOR"))
                .andExpect(status().isForbidden());
        api.put(base + "/members", teacher.token(), member("khong-co@lms.test", "ASSISTANT"))
                .andExpect(status().isNotFound());

        api.delete(base + "/members/" + assistant.id(), teacher.token()).andExpect(status().isNoContent());
        api.get(base, assistant.token()).andExpect(status().isForbidden());
        api.delete(base + "/members/" + teacher.id(), teacher.token())
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("last_instructor"));
    }

    @Test
    void listsSeparatePublishedCatalogFromMyCourses() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newUser(false);
        var visible = CourseFixture.published(api, teacher, 1);
        var created = api.post("/api/v1/courses", teacher.token(), "{\"title\":\"Nháp\"}");
        String draftId = ApiTestClient.read(created, "$.id");
        var student = api.newUser(false);

        api.get("/api/v1/courses?size=100", student.token())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id").value(not(hasItem(draftId))))
                .andExpect(jsonPath("$.total").isNumber());
        api.get("/api/v1/courses/mine", teacher.token())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[*].id").value(hasItem(draftId)))
                .andExpect(jsonPath("$.items[*].id").value(hasItem(visible.courseId())));
        api.get("/api/v1/courses/mine?page=1&size=1", teacher.token())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.page").value(1));
        api.get("/api/v1/courses/mine", student.token()).andExpect(jsonPath("$.total").value(0));
        api.get("/api/v1/courses?page=-3&size=100000", student.token())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(100));
    }
}
