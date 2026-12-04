package com.lms.learning;

import com.lms.TestcontainersConfiguration;
import com.lms.learning.application.port.out.EnrollmentRepository;
import com.lms.learning.application.usecase.RecordWatch;
import com.lms.learning.domain.enrollment.WatchedSegments.Segment;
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
import java.util.concurrent.Executors;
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
    @Autowired RecordWatch recordWatch;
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
        var course = CourseFixture.published(api, api.newInstructor(), 2);
        var student = api.newStudent();
        var enrollmentId = enroll(api, student, course);
        var path = "/api/v1/enrollments/" + enrollmentId + "/lessons/" + course.lessonIds().getFirst()
                + "/completion";

        api.post(path, student.token(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.progressPercent").value(50));
        api.post(path, student.token(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.progressPercent").value(50));
        api.post(path, api.newStudent().token(), null).andExpect(status().isForbidden());
        api.post("/api/v1/courses/" + course.courseId() + "/enrollments", student.token(), null)
                .andExpect(status().isConflict());
    }

    @Test
    void concurrentWatchReportsKeepBothSegments() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();
        String sectionId = ApiTestClient.read(api.get(base, teacher.token()), "$.sections[0].id");
        var created = api.post(base + "/sections/" + sectionId + "/lessons", teacher.token(),
                        "{\"title\":\"Video\",\"type\":\"VIDEO\","
                                + "\"data\":{\"source\":\"YOUTUBE\",\"youtubeId\":\"dQw4w9WgXcQ\"}}")
                .andExpect(status().isCreated());
        var video = UUID.fromString(ApiTestClient.read(created, "$.id"));
        var student = api.newStudent();
        var enrollmentId = UUID.fromString(enroll(api, student, course));
        var firstDone = "/api/v1/enrollments/" + enrollmentId + "/lessons/"
                + course.lessonIds().getFirst() + "/completion";
        api.post(firstDone, student.token(), null).andExpect(status().isOk());
        api.post("/api/v1/enrollments/" + enrollmentId + "/lessons/" + video + "/completion",
                        student.token(), null)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("video_not_watched"));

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

        // Luồng riêng, đủ hai luồng: commonPool trên máy một hoặc hai nhân chỉ có một luồng nên
        // rào chắn hai bên sẽ đứng chờ mãi
        var pool = Executors.newFixedThreadPool(2);
        try {
            var futures = java.util.stream.Stream.of(new Segment(0, 40), new Segment(40, 80))
                    .map(segment -> CompletableFuture.runAsync(() -> recordWatch.execute(new RecordWatch.Command(
                            student.id(), enrollmentId, video, 100, segment.to(), java.util.List.of(segment))), pool))
                    .toArray(CompletableFuture[]::new);
            CompletableFuture.allOf(futures).get(30, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }

        assertThat(loads.get()).as("một bên phải tải lại vì xung đột phiên bản").isEqualTo(3);
        var saved = enrollments.findById(enrollmentId).orElseThrow();
        assertThat(saved.watch(video).orElseThrow().watchedPercent()).isEqualTo(80);
        assertThat(saved.hasCompleted(video)).isTrue();
        assertThat(saved.completedAt()).isPresent();

        api.put("/api/v1/enrollments/" + enrollmentId + "/lessons/" + video + "/watch", student.token(),
                        "{\"durationSeconds\":100,\"positionSeconds\":55,\"segments\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.positionSeconds").value(55))
                .andExpect(jsonPath("$.completed").value(true));
    }
}
