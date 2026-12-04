package com.lms;

import com.lms.application.usecase.learning.CompleteLesson;
import com.lms.application.event.learning.LessonCompleted;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Một luồng mỏng xuyên identity → course → learning → engagement. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class WalkingSkeletonIT {

    @Autowired WebApplicationContext context;
    @Autowired UnitOfWork unitOfWork;
    @Autowired EventPublisher publisher;
    @Autowired CompleteLesson completeLesson;
    @Autowired JdbcTemplate jdbc;

    @Test
    void courseStatisticsFollowStudentActivity() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var student = api.newStudent();
        var course = CourseFixture.published(api, teacher, 1);
        var statsPath = "/api/v1/courses/" + course.courseId() + "/stats";

        var enrolled = api.post("/api/v1/courses/" + course.courseId() + "/enrollments",
                student.token(), null).andExpect(status().isCreated());
        String enrollmentId = ApiTestClient.read(enrolled, "$.id");
        api.post("/api/v1/enrollments/" + enrollmentId + "/lessons/"
                        + course.lessonIds().getFirst() + "/completion", student.token(), null)
                .andExpect(status().isOk());

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                api.get(statsPath, teacher.token())
                        .andExpect(jsonPath("$.studentCount").value(1))
                        .andExpect(jsonPath("$.completedLessonCount").value(1)));
        api.get(statsPath, student.token()).andExpect(status().isForbidden());

        // Giao lại cùng một event hai lần: số liệu chỉ được cộng một lần cho eventId đó
        var duplicate = new LessonCompleted(UUID.randomUUID(), Instant.now(),
                UUID.fromString(enrollmentId), student.id(), UUID.fromString(course.courseId()),
                UUID.fromString(course.lessonIds().getFirst()), 100);
        // Lần giao thứ hai chỉ phát khi lần đầu đã xong: Modulith nhận diện publication theo nội dung
        // event, nên hai bản giống hệt đang xử lý cùng lúc sẽ trỏ vào cùng một publication
        for (int i = 0; i < 2; i++) {
            unitOfWork.execute(() -> {
                publisher.publish(List.of(duplicate));
                return null;
            });
            await().atMost(Duration.ofSeconds(10))
                    .untilAsserted(() -> assertThat(incompletePublications()).isZero());
        }
        api.get(statsPath, teacher.token()).andExpect(jsonPath("$.completedLessonCount").value(2));
    }

    @Test
    void rolledBackUseCaseLeavesNeitherDataNorEvent() throws Exception {
        var api = new ApiTestClient(context);
        var student = api.newStudent();
        var course = CourseFixture.published(api, api.newInstructor(), 1);
        var enrolled = api.post("/api/v1/courses/" + course.courseId() + "/enrollments",
                student.token(), null).andExpect(status().isCreated());
        var enrollmentId = UUID.fromString(ApiTestClient.read(enrolled, "$.id"));
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(incompletePublications()).isZero());
        int publicationsBefore = publications();

        assertThatThrownBy(() -> unitOfWork.execute(() -> {
            completeLesson.execute(new CompleteLesson.Command(
                    student.id(), enrollmentId, UUID.fromString(course.lessonIds().getFirst())));
            throw new IllegalStateException("fail after the use case");
        })).hasMessage("fail after the use case");

        assertThat(publications()).isEqualTo(publicationsBefore);
        assertThat(jdbc.queryForObject(
                "select count(*) from learning.completed_lessons where enrollment_id = ?",
                Integer.class, enrollmentId)).isZero();
    }

    private int publications() {
        return jdbc.queryForObject("select count(*) from event_publication", Integer.class);
    }

    private int incompletePublications() {
        return jdbc.queryForObject(
                "select count(*) from event_publication where completion_date is null", Integer.class);
    }
}
