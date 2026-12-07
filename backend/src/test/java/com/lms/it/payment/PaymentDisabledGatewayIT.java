package com.lms.it.payment;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Gateway trống: không tạo được đơn, không lưu đơn PENDING nào, cổng giả không dùng được. */
@SpringBootTest(properties = "lms.payment.gateway=")
@Import(TestcontainersConfiguration.class)
class PaymentDisabledGatewayIT {

    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;

    @Test
    void creatingAnOrderFailsAndStoresNothing() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        api.put("/api/v1/courses/" + course.courseId() + "/price", teacher.token(), "{\"amountVnd\":199000}")
                .andExpect(status().isOk());
        var student = api.newStudent();

        api.post("/api/v1/orders", student.token(), "{\"courseId\":\"" + course.courseId() + "\"}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("payment_disabled"));

        assertThat(jdbc.queryForObject("select count(*) from orders where user_id = ?::uuid",
                Integer.class, student.id().toString())).isZero();
        api.get("/api/v1/orders/mine", student.token()).andExpect(jsonPath("$.total").value(0));
    }
}
