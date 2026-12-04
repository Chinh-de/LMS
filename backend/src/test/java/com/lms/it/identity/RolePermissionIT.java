package com.lms.it.identity;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class RolePermissionIT {

    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;

    // Các test khác dùng chung CSDL, nên trả quyền về mặc định
    @AfterEach
    void restoreDefaults() {
        jdbc.update("delete from identity.role_permissions");
    }

    @Test
    void adminsGrantAndRevokeRolePermissionsWithImmediateEffect() throws Exception {
        var api = new ApiTestClient(context);
        var admin = api.newAdmin();
        var teacher = api.newInstructor();
        var roles = "/api/v1/admin/roles";

        api.get(roles, teacher.token()).andExpect(status().isForbidden());
        api.get(roles, admin.token())
                .andExpect(jsonPath("$[?(@.role=='ADMIN')].permissions[*]").value(hasItem("USER_MANAGE")));

        var category = "{\"name\":\"Quyền " + UUID.randomUUID() + "\"}";
        api.post("/api/v1/admin/categories", teacher.token(), category).andExpect(status().isForbidden());
        api.put(roles + "/INSTRUCTOR/permissions/CATEGORY_MANAGE", admin.token(), "{\"granted\":true}")
                .andExpect(status().isNoContent());
        api.get("/api/v1/auth/me", teacher.token())
                .andExpect(jsonPath("$.permissions").value(hasItem("CATEGORY_MANAGE")));
        api.post("/api/v1/admin/categories", teacher.token(), category).andExpect(status().isCreated());

        api.put(roles + "/INSTRUCTOR/permissions/COURSE_CREATE", admin.token(), "{\"granted\":false}")
                .andExpect(status().isNoContent());
        api.post("/api/v1/courses", teacher.token(), "{\"title\":\"Khóa\"}").andExpect(status().isForbidden());
        api.get("/api/v1/auth/me", teacher.token())
                .andExpect(jsonPath("$.permissions").value(not(hasItem("COURSE_CREATE"))));

        // Quyền quản lý người dùng cố định ở admin: không tự khóa mình ra ngoài, không biến vai trò khác thành admin
        api.put(roles + "/ADMIN/permissions/USER_MANAGE", admin.token(), "{\"granted\":false}")
                .andExpect(status().isUnprocessableContent());
        api.put(roles + "/STUDENT/permissions/USER_MANAGE", admin.token(), "{\"granted\":true}")
                .andExpect(status().isUnprocessableContent());
        api.put(roles + "/STUDENT/permissions/COURSE_CREATE", teacher.token(), "{\"granted\":true}")
                .andExpect(status().isForbidden());
        // Được cấp quyền danh mục không mở các trang quản trị khác
        api.get("/api/v1/admin/users", teacher.token()).andExpect(status().isForbidden());

        api.get("/api/v1/course-roles", teacher.token())
                .andExpect(jsonPath("$[?(@.role=='ASSISTANT')].permissions[*]").value(hasItem("SUBMISSION_GRADE")));
    }
}
