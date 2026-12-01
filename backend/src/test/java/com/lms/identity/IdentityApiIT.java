package com.lms.identity;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class IdentityApiIT {

    @Autowired WebApplicationContext context;
    private ApiTestClient api;

    @BeforeEach
    void setUp() {
        api = new ApiTestClient(context);
    }

    @Test
    void meRequiresAValidToken() throws Exception {
        api.get("/api/v1/auth/me", null).andExpect(status().isUnauthorized());
        api.get("/api/v1/auth/me", "garbage").andExpect(status().isUnauthorized());
    }

    @Test
    void loggedInUserSeesOwnProfile() throws Exception {
        var user = api.newUser(false);

        api.get("/api/v1/auth/me", user.token())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(user.email()))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void regularUserCannotUseAdminApi() throws Exception {
        var user = api.newUser(false);

        api.patch("/api/v1/admin/users/" + user.id(), user.token(), "{\"role\":\"ADMIN\"}")
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyAdminsListAccountsAndPasswordHashesStayHidden() throws Exception {
        var admin = api.newUser(true);

        api.get("/api/v1/admin/users", api.newUser(false).token()).andExpect(status().isForbidden());
        api.get("/api/v1/admin/users?size=1", admin.token()).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].email").isNotEmpty())
                .andExpect(jsonPath("$.items[0].passwordHash").doesNotExist());
    }

    @Test
    void lockingAUserInvalidatesTheirExistingToken() throws Exception {
        var admin = api.newUser(true);
        var user = api.newUser(false);

        api.patch("/api/v1/admin/users/" + user.id(), admin.token(), "{\"status\":\"LOCKED\"}")
                .andExpect(status().isNoContent());

        api.get("/api/v1/auth/me", user.token()).andExpect(status().isUnauthorized());
    }

    @Test
    void roleChangeAppliesToAnExistingToken() throws Exception {
        var admin = api.newUser(true);
        var other = api.newUser(true);

        api.patch("/api/v1/admin/users/" + other.id(), admin.token(), "{\"role\":\"USER\"}")
                .andExpect(status().isNoContent());

        api.patch("/api/v1/admin/users/" + admin.id(), other.token(), "{\"role\":\"USER\"}")
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCannotLockOrDemoteThemselves() throws Exception {
        var admin = api.newUser(true);

        api.patch("/api/v1/admin/users/" + admin.id(), admin.token(), "{\"status\":\"LOCKED\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("cannot_change_self"));
    }

    @Test
    void repeatedFailuresBlockFurtherLoginAttempts() throws Exception {
        var user = api.newUser(false);
        var wrong = "{\"email\":\"" + user.email() + "\",\"password\":\"nope\"}";
        var right = "{\"email\":\"" + user.email() + "\",\"password\":\"test-password\"}";
        for (int i = 0; i < 5; i++) {
            api.post("/api/v1/auth/login", null, wrong).andExpect(status().isUnprocessableContent());
        }

        api.post("/api/v1/auth/login", null, right)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("too_many_attempts"));
    }

    @Test
    void successfulLoginResetsTheFailureCount() throws Exception {
        var user = api.newUser(false);
        var wrong = "{\"email\":\"" + user.email() + "\",\"password\":\"nope\"}";
        var right = "{\"email\":\"" + user.email() + "\",\"password\":\"test-password\"}";
        for (int round = 0; round < 2; round++) {
            for (int i = 0; i < 4; i++) {
                api.post("/api/v1/auth/login", null, wrong).andExpect(status().isUnprocessableContent());
            }
            api.post("/api/v1/auth/login", null, right).andExpect(status().isOk());
        }
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        var user = api.newUser(false);

        api.post("/api/v1/auth/login", null,
                        "{\"email\":\"" + user.email() + "\",\"password\":\"nope\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("invalid_credentials"));
    }
}
