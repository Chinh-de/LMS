package com.lms.review;

import com.lms.TestcontainersConfiguration;
import com.lms.application.port.review.ReviewStore;
import com.lms.domain.review.CourseReview;
import com.lms.kernel.PageQuery;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ReviewPersistenceIT {

    @Autowired WebApplicationContext context;
    @Autowired ReviewStore store;
    @Autowired JdbcTemplate jdbc;

    @Test
    void persistsSummarizesHidesAndDeletesReviews() throws Exception {
        var api = new ApiTestClient(context);
        var instructor = api.newInstructor();
        var s1 = api.newStudent();
        var s2 = api.newStudent();
        var courseId = UUID.fromString(CourseFixture.published(api, instructor, 1).courseId());

        var t1 = Instant.parse("2026-12-05T10:00:00Z");
        var r1 = store.save(CourseReview.submit(courseId, s1.id(), 5, "Tuyệt vời", t1));
        store.save(CourseReview.submit(courseId, s2.id(), 4, "Khá hay", t1.plusSeconds(10)));

        assertThat(store.summarizeVisible(courseId).average()).isEqualTo(4.5);
        assertThat(store.summarizeVisible(courseId).count()).isEqualTo(2);
        assertThat(store.findVisibleByCourse(courseId, new PageQuery(0, 10)).items())
                .hasSize(2)
                .allSatisfy(item -> assertThat(item.authorName()).isNotBlank());

        store.save(r1.withHidden(true));
        assertThat(store.summarizeVisible(courseId).average()).isEqualTo(4.0);
        assertThat(store.summarizeVisible(courseId).count()).isEqualTo(1);

        assertThat(store.deleteByCourseAndUser(courseId, s2.id())).isTrue();
        assertThat(store.findByCourseAndUser(courseId, s2.id())).isEmpty();
    }

    @Test
    void concurrentFirstReviewsCreateSingleRow() throws Exception {
        var api = new ApiTestClient(context);
        var instructor = api.newInstructor();
        var student = api.newStudent();
        var courseId = UUID.fromString(CourseFixture.published(api, instructor, 1).courseId());

        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var f1 = pool.submit(() -> {
                start.await();
                return store.save(CourseReview.submit(courseId, student.id(), 4, "Lần 1", Instant.now()));
            });
            var f2 = pool.submit(() -> {
                start.await();
                return store.save(CourseReview.submit(courseId, student.id(), 5, "Lần 2", Instant.now()));
            });
            start.countDown();
            f1.get(10, TimeUnit.SECONDS);
            f2.get(10, TimeUnit.SECONDS);
        }

        Integer rows = jdbc.queryForObject(
                "select count(*) from reviews where course_id = ? and user_id = ?",
                Integer.class, courseId, student.id());
        assertThat(rows).isEqualTo(1);
    }
}
