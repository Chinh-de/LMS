package com.lms.config;

import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.identity.UserDirectory;
import com.lms.application.api.identity.UserPermissions;
import com.lms.application.api.learning.CourseParticipants;
import com.lms.application.port.review.ReviewStore;
import com.lms.application.shared.UnitOfWork;
import com.lms.application.usecase.review.BrowseCourseReviewsUseCase;
import com.lms.application.usecase.review.ModerateReviewsUseCase;
import com.lms.application.usecase.review.ReviewCourseUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Nối port với adapter và khai báo bean use case của module review. */
@Configuration(proxyBeanMethods = false)
class ReviewConfig {

    @Bean
    ReviewCourseUseCase reviewCourseUseCase(ReviewStore store, CourseParticipants participants,
                                            CourseSummaryQuery courses, UserDirectory users,
                                            UnitOfWork unitOfWork, Clock clock) {
        return new ReviewCourseUseCase(store, participants, courses, users, unitOfWork, clock);
    }

    @Bean
    BrowseCourseReviewsUseCase browseCourseReviewsUseCase(ReviewStore store, CourseSummaryQuery courses) {
        return new BrowseCourseReviewsUseCase(store, courses);
    }

    @Bean
    ModerateReviewsUseCase moderateReviewsUseCase(ReviewStore store, UserPermissions permissions,
                                                  CourseSummaryQuery courses, UserDirectory users,
                                                  UnitOfWork unitOfWork) {
        return new ModerateReviewsUseCase(store, permissions, courses, users, unitOfWork);
    }
}
