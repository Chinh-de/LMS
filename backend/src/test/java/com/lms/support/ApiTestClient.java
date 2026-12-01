package com.lms.support;

import com.jayway.jsonpath.JsonPath;
import com.lms.identity.application.port.PasswordHasher;
import com.lms.identity.application.port.UserRepository;
import com.lms.identity.domain.user.Email;
import com.lms.identity.domain.user.SystemRole;
import com.lms.identity.domain.user.User;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Gọi API qua đúng chuỗi filter bảo mật, đăng nhập thật để lấy token. */
public class ApiTestClient {

    private static final String PASSWORD = "test-password";

    public record TestUser(UUID id, String email, String token) {}

    private final MockMvc mvc;
    private final UserRepository users;
    private final PasswordHasher hasher;

    public ApiTestClient(WebApplicationContext context) {
        this.mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        this.users = context.getBean(UserRepository.class);
        this.hasher = context.getBean(PasswordHasher.class);
    }

    public TestUser newStudent() throws Exception {
        return newUser(SystemRole.STUDENT);
    }

    public TestUser newInstructor() throws Exception {
        return newUser(SystemRole.INSTRUCTOR);
    }

    public TestUser newAdmin() throws Exception {
        return newUser(SystemRole.ADMIN);
    }

    private TestUser newUser(SystemRole role) throws Exception {
        var id = UUID.randomUUID();
        var email = id + "@lms.test";
        users.save(User.register(id, new Email(email), "Người dùng thử", hasher.hash(PASSWORD),
                role));
        var login = post("/api/v1/auth/login", null,
                "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}")
                .andExpect(status().isOk());
        return new TestUser(id, email, read(login, "$.accessToken"));
    }

    public ResultActions get(String path, String token) throws Exception {
        return send(HttpMethod.GET, path, token, null);
    }

    public ResultActions post(String path, String token, String json) throws Exception {
        return send(HttpMethod.POST, path, token, json);
    }

    public ResultActions put(String path, String token, String json) throws Exception {
        return send(HttpMethod.PUT, path, token, json);
    }

    public ResultActions delete(String path, String token) throws Exception {
        return send(HttpMethod.DELETE, path, token, null);
    }

    public ResultActions patch(String path, String token, String json) throws Exception {
        return send(HttpMethod.PATCH, path, token, json);
    }

    public static <T> T read(ResultActions result, String jsonPath) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), jsonPath);
    }

    private ResultActions send(HttpMethod method, String path, String token, String json) throws Exception {
        var builder = request(method, path);
        if (token != null) {
            builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (json != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(builder);
    }
}
