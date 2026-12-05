package com.lms.it.promotion;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import java.util.Locale;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CouponApiIT {

    @Autowired WebApplicationContext context;

    private static String body(String code, String type, long value, String extra) {
        return "{\"code\":\"" + code + "\",\"type\":\"" + type + "\",\"value\":" + value
                + ",\"startsAt\":\"2026-01-01T00:00:00Z\",\"endsAt\":\"2027-01-01T00:00:00Z\"" + extra + "}";
    }

    @Test
    void managerCreatesListsAndDisablesCoupons() throws Exception {
        var api = new ApiTestClient(context);
        var admin = api.newAdmin();
        var code = "API" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);

        var created = api.post("/api/v1/coupons", admin.token(),
                        body(code.toLowerCase(Locale.ROOT), "PERCENT", 20, ",\"maxUses\":5"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.type").value("PERCENT"))
                .andExpect(jsonPath("$.value").value(20))
                .andExpect(jsonPath("$.maxUses").value(5))
                .andExpect(jsonPath("$.courseId").isEmpty())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.used").value(0));
        String id = ApiTestClient.read(created, "$.id");

        api.post("/api/v1/coupons", admin.token(), body(code, "AMOUNT", 10_000, ""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("coupon_code_taken"));

        api.get("/api/v1/coupons?page=0&size=100", admin.token())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id").value(hasItem(id)));

        api.post("/api/v1/coupons/" + id + "/disable", admin.token(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        api.post("/api/v1/coupons/" + UUID.randomUUID() + "/disable", admin.token(), null)
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidInput() throws Exception {
        var api = new ApiTestClient(context);
        var admin = api.newAdmin();

        api.post("/api/v1/coupons", admin.token(), body("AB", "PERCENT", 10, ""))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("invalid_coupon_code"));
        api.post("/api/v1/coupons", admin.token(), body("GIAM2026", "PERCENT", 101, ""))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("invalid_discount_value"));
        api.post("/api/v1/coupons", admin.token(), body("GIAM2026", "FREE", 10, ""))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("invalid_discount_type"));
        api.post("/api/v1/coupons", admin.token(), "{\"code\":\"GIAM2026\",\"type\":\"AMOUNT\",\"value\":1000}")
                .andExpect(status().isBadRequest());
        api.post("/api/v1/coupons", admin.token(),
                        body("GIAM2026", "AMOUNT", 1000, ",\"courseId\":\"" + UUID.randomUUID() + "\""))
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyManagersReachTheApi() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var student = api.newStudent();

        api.get("/api/v1/coupons", null).andExpect(status().isUnauthorized());
        api.get("/api/v1/coupons", student.token()).andExpect(status().isForbidden());
        api.post("/api/v1/coupons", teacher.token(), body("GIAM2026", "AMOUNT", 1000, ""))
                .andExpect(status().isForbidden());
        api.post("/api/v1/coupons/" + UUID.randomUUID() + "/disable", student.token(), null)
                .andExpect(status().isForbidden());
    }
}
