package com.lms.learning;

import com.lms.course.contracts.CourseAssetUsageQuery;
import com.lms.course.contracts.CourseEnrollmentPolicy;
import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.learning.application.port.EnrollmentRepository;
import com.lms.learning.application.query.EnrolledStudentAudience;
import com.lms.learning.application.usecase.CompleteLesson;
import com.lms.learning.application.usecase.CompleteLessonUseCase;
import com.lms.learning.application.usecase.EnrollUseCase;
import com.lms.learning.infrastructure.RetryingCompleteLesson;
import com.lms.shared.application.EventPublisher;
import com.lms.shared.application.UnitOfWork;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
class LearningConfig {

    @Bean
    EnrollUseCase enrollUseCase(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                                CourseEnrollmentPolicy policy, UnitOfWork unitOfWork,
                                EventPublisher publisher, Clock clock) {
        return new EnrollUseCase(enrollments, outlines, policy, unitOfWork, publisher, clock);
    }

    @Bean
    EnrolledStudentAudience enrolledStudentAudience(EnrollmentRepository enrollments,
                                                    CourseAssetUsageQuery usage) {
        return new EnrolledStudentAudience(enrollments, usage);
    }

    @Bean
    CompleteLesson completeLesson(EnrollmentRepository enrollments, CourseOutlineQuery outlines,
                                  UnitOfWork unitOfWork, EventPublisher publisher, Clock clock) {
        return new RetryingCompleteLesson(
                new CompleteLessonUseCase(enrollments, outlines, unitOfWork, publisher, clock));
    }
}
