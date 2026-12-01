package com.lms.shared.infrastructure.web;

import com.lms.shared.kernel.ConflictException;
import com.lms.shared.kernel.DomainException;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.NotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiExceptionHandlerTest {

    record Input(@NotBlank String title) {}

    @RestController
    static class FailingController {
        @GetMapping("/fail/{kind}")
        void fail(@PathVariable("kind") String kind) {
            throw switch (kind) {
                case "notfound" -> new NotFoundException("missing", "m");
                case "forbidden" -> new ForbiddenException("denied", "m");
                case "conflict" -> new ConflictException("duplicate", "m");
                case "locking" -> new OptimisticLockingFailureException("stale");
                case "rule" -> new DomainException("rule_broken", "m");
                default -> new IllegalStateException("secret internal detail");
            };
        }

        @PostMapping("/input")
        void input(@Valid @RequestBody Input input) {
        }
    }

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new FailingController())
            .setControllerAdvice(new ApiExceptionHandler())
            .build();

    @ParameterizedTest
    @CsvSource({
            "notfound, 404, missing",
            "forbidden, 403, denied",
            "conflict, 409, duplicate",
            "locking, 409, concurrent_update",
            "rule, 422, rule_broken",
            "other, 500, internal_error"})
    void mapsExceptionToStatusAndCode(String kind, int expectedStatus, String code) throws Exception {
        mvc.perform(get("/fail/" + kind))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.code").value(code));
    }

    @Test
    void unexpectedErrorDoesNotLeakDetails() throws Exception {
        mvc.perform(get("/fail/other"))
                .andExpect(content().string(not(containsString("secret"))));
    }

    @Test
    void validationErrorListsFields() throws Exception {
        mvc.perform(post("/input").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(jsonPath("$.errors[0].field").value("title"));
    }

    @Test
    void frameworkErrorsKeepTheirStatus() throws Exception {
        mvc.perform(get("/input")).andExpect(status().isMethodNotAllowed());
    }
}
