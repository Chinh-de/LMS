package com.lms.it.course;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CourseSettingsApiIT {

    @Autowired WebApplicationContext context;

    @Test
    void onlyAdminManagesCategoriesAndTheCatalogCanBeFiltered() throws Exception {
        var api = new ApiTestClient(context);
        var admin = api.newAdmin();
        var teacher = api.newInstructor();
        var name = "{\"name\":\"Danh mục " + UUID.randomUUID() + "\"}";

        api.post("/api/v1/admin/categories", teacher.token(), name).andExpect(status().isForbidden());
        var created = api.post("/api/v1/admin/categories", admin.token(), name)
                .andExpect(status().isCreated());
        String categoryId = ApiTestClient.read(created, "$.id");
        api.post("/api/v1/admin/categories", admin.token(), name).andExpect(status().isConflict());

        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        api.put(base + "/category", teacher.token(), "{\"categoryId\":\"" + UUID.randomUUID() + "\"}")
                .andExpect(status().isNotFound());
        api.put(base + "/category", teacher.token(), "{\"categoryId\":\"" + categoryId + "\"}")
                .andExpect(status().isNoContent());

        api.get("/api/v1/courses?categoryId=" + categoryId, teacher.token())
                .andExpect(jsonPath("$.items[*].id").value(contains(course.courseId())));

        api.delete("/api/v1/admin/categories/" + categoryId, admin.token())
                .andExpect(status().isNoContent());
        api.get(base, teacher.token()).andExpect(jsonPath("$.categoryId").isEmpty());
    }

    @Test
    void onlyTheInstructorRenamesTheCourse() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();

        api.put(base + "/title", api.newInstructor().token(), "{\"title\":\"Khác\"}").andExpect(status().isForbidden());
        api.put(base + "/title", teacher.token(), "{\"title\":\" \"}").andExpect(status().isBadRequest());
        api.put(base + "/title", teacher.token(), "{\"title\":\"  Kiến trúc phần mềm \"}").andExpect(status().isNoContent());

        api.get(base, teacher.token()).andExpect(jsonPath("$.title").value("Kiến trúc phần mềm"));
    }

    @Test
    void enrollmentCodeIsRequiredOnceEnabled() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        var student = api.newStudent();

        api.post(base + "/enrollment-code", student.token(), null).andExpect(status().isForbidden());
        var generated = api.post(base + "/enrollment-code", teacher.token(), null)
                .andExpect(status().isOk());
        String code = ApiTestClient.read(generated, "$.code");
        api.get(base, teacher.token()).andExpect(jsonPath("$.enrollmentCode").value(code));

        api.post(base + "/enrollments", student.token(), null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("invalid_enrollment_code"));
        api.post(base + "/enrollments", student.token(), "{\"code\":\"SAI12345\"}")
                .andExpect(status().isForbidden());
        api.post(base + "/enrollments", student.token(), "{\"code\":\"" + code.toLowerCase() + "\"}")
                .andExpect(status().isCreated());

        api.delete(base + "/enrollment-code", teacher.token()).andExpect(status().isNoContent());
        api.post(base + "/enrollments", api.newStudent().token(), null).andExpect(status().isCreated());
    }

    @Test
    void instructorCopiesACourse() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 2);
        var base = "/api/v1/courses/" + course.courseId();

        api.post(base + "/copy", api.newStudent().token(), null).andExpect(status().isForbidden());
        var copied = api.post(base + "/copy", teacher.token(), null).andExpect(status().isCreated());
        String copyId = ApiTestClient.read(copied, "$.id");

        api.get("/api/v1/courses/" + copyId, teacher.token())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.sections[0].lessons.length()").value(2));
    }
}
