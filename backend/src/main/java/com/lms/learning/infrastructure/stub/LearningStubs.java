package com.lms.learning.infrastructure.stub;

import com.lms.assessment.contracts.CourseStudents;
import com.lms.assessment.contracts.QuizAccessPolicy;
import com.lms.learning.contracts.CourseParticipants;
import com.lms.learning.contracts.EnrollmentStatistics;
import com.lms.media.contracts.MediaContributorPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * STUB tạm thời cho contract learning công bố và SPI learning cài đặt cho assessment, media. Trả rỗng, chính sách
 * cho phép. Viết bản thật thì xóa @Bean tương ứng. Thay bởi các issue #8 đến #12.
 */
@Configuration(proxyBeanMethods = false)
class LearningStubs {

    @Bean
    CourseParticipants stubCourseParticipants() {
        return new CourseParticipants() {
            @Override
            public List<UUID> studentIds(UUID courseId) {
                return List.of();
            }

            @Override
            public List<StudentProgress> progress(UUID courseId) {
                return List.of();
            }

            @Override
            public List<Instant> enrollmentDates(UUID courseId) {
                return List.of();
            }

            @Override
            public boolean canOpenLesson(UUID userId, UUID courseId, UUID lessonId) {
                return true;
            }
        };
    }

    @Bean
    EnrollmentStatistics stubEnrollmentStatistics() {
        return new EnrollmentStatistics() {
            @Override
            public long activeEnrollments() {
                return 0;
            }

            @Override
            public Map<UUID, Integer> largestCourses(int limit) {
                return Map.of();
            }

            @Override
            public List<Instant> activeEnrollmentDatesSince(Instant from) {
                return List.of();
            }
        };
    }

    @Bean
    CourseStudents stubCourseStudents() {
        return (userId, courseId) -> true;
    }

    @Bean
    QuizAccessPolicy stubQuizAccessPolicy() {
        return (studentId, courseId, quizId) -> true;
    }

    @Bean
    MediaContributorPolicy stubMediaContributorPolicy() {
        return (userId, courseId) -> true;
    }
}
