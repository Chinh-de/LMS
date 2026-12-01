package com.lms.engagement;

import com.lms.course.contracts.CourseMembershipQuery;
import com.lms.engagement.application.port.CourseStatsStore;
import com.lms.engagement.application.usecase.GetCourseStatsUseCase;
import com.lms.engagement.application.usecase.ProjectEnrollmentUseCase;
import com.lms.engagement.application.usecase.ProjectLessonCompletionUseCase;
import com.lms.shared.application.IdempotentConsumer;
import com.lms.shared.application.UnitOfWork;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class EngagementConfig {

    @Bean
    ProjectEnrollmentUseCase projectEnrollmentUseCase(CourseStatsStore stats, IdempotentConsumer consumer,
                                                      UnitOfWork unitOfWork) {
        return new ProjectEnrollmentUseCase(stats, consumer, unitOfWork);
    }

    @Bean
    ProjectLessonCompletionUseCase projectLessonCompletionUseCase(
            CourseStatsStore stats, IdempotentConsumer consumer, UnitOfWork unitOfWork) {
        return new ProjectLessonCompletionUseCase(stats, consumer, unitOfWork);
    }

    @Bean
    GetCourseStatsUseCase getCourseStatsUseCase(CourseStatsStore stats, CourseMembershipQuery memberships) {
        return new GetCourseStatsUseCase(stats, memberships);
    }
}
