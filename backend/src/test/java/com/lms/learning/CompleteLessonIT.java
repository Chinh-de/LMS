package com.lms.learning;

import com.lms.TestcontainersConfiguration;
import com.lms.learning.application.port.EnrollmentRepository;
import com.lms.learning.application.usecase.CompleteLesson;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CompleteLessonIT {

    @Autowired WebApplicationContext context;
    @Autowired CompleteLesson completeLesson;
    @MockitoSpyBean EnrollmentRepository enrollments;

    private static String enroll(ApiTestClient api, ApiTestClient.TestUser student, CourseFixture course)
            throws Exception {
        var response = api.post("/api/v1/courses/" + course.courseId() + "/enrollments",
                student.token(), null).andExpect(status().isCreated());
        return ApiTestClient.read(response, "$.id");
    }

    @Test
    void studentCompletesALessonThroughTheApi() throws Exception {
        var api = new ApiTestClient(context);
        var course = CourseFixture.published(api, api.newUser(false), 2);
        var student = api.newUser(false);
        var enrollmentId = enroll(api, student, course);
        var path = "/api/v1/enrollments/" + enrollmentId + "/lessons/" + course.lessonIds().getFirst()
                + "/completion";

        api.post(path, student.token(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.progressPercent").value(50));
        api.post(path, student.token(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.progressPercent").value(50));
        api.post(path, api.newUser(false).token(), null).andExpect(status().isForbidden());
        api.post("/api/v1/courses/" + course.courseId() + "/enrollments", student.token(), null)
                .andExpect(status().isConflict());
    }

    @Test
    void concurrentCompletionsKeepBothLessons() throws Exception {
        var api = new ApiTestClient(context);
        var course = CourseFixture.published(api, api.newUser(false), 2);
        var student = api.newUser(false);
        var enrollmentId = UUID.fromString(enroll(api, student, course));

        // Ép hai transaction cùng đọc một phiên bản trước khi bên nào được ghi
        var bothLoaded = new CyclicBarrier(2);
        var loads = new AtomicInteger();
        doAnswer(invocation -> {
            var result = invocation.callRealMethod();
            if (loads.incrementAndGet() <= 2) {
                bothLoaded.await(10, TimeUnit.SECONDS);
            }
            return result;
        }).when(enrollments).findById(any());

        var futures = course.lessonIds().stream()
                .map(lessonId -> CompletableFuture.runAsync(() -> completeLesson.execute(
                        new CompleteLesson.Command(student.id(), enrollmentId, UUID.fromString(lessonId)))))
                .toArray(CompletableFuture[]::new);
        CompletableFuture.allOf(futures).get(30, TimeUnit.SECONDS);

        assertThat(loads.get()).as("một bên phải tải lại vì xung đột phiên bản").isEqualTo(3);
        assertThat(enrollments.findById(enrollmentId).orElseThrow().completedLessons())
                .containsExactlyInAnyOrderElementsOf(
                        course.lessonIds().stream().map(UUID::fromString).toList());
    }
}
