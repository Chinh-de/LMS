package com.lms.assessment.infrastructure.stub;

import com.lms.assessment.contracts.CourseScores;
import com.lms.course.contracts.QuizCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;
import java.util.Optional;

/**
 * STUB tạm thời cho contract assessment công bố và SPI {@link QuizCatalog} assessment cài đặt cho course.
 * Viết bản thật thì xóa @Bean tương ứng. Thay bởi các issue #36 và #39.
 */
@Configuration(proxyBeanMethods = false)
class AssessmentStubs {

    @Bean
    CourseScores stubCourseScores() {
        return courseId -> Map.of();
    }

    @Bean
    QuizCatalog stubQuizCatalog() {
        return quizId -> Optional.empty();
    }
}
