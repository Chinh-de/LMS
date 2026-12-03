package com.lms.course.infrastructure.stub;

import com.lms.course.contracts.CourseAssetUsageQuery;
import com.lms.course.contracts.CourseEnrollmentPolicy;
import com.lms.course.contracts.CourseMembershipQuery;
import com.lms.course.contracts.CourseOutlineQuery;
import com.lms.course.contracts.CourseStatistics;
import com.lms.course.contracts.CourseSummaryQuery;
import com.lms.course.contracts.LessonContentQuery;
import com.lms.course.contracts.TaughtCourses;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * STUB tạm thời cho contract của course: trả rỗng, chính sách cho phép. Viết bản thật thì xóa @Bean tương ứng.
 * Thay bởi các issue #17 đến #23.
 */
@Configuration(proxyBeanMethods = false)
class CourseStubs {

    @Bean
    CourseOutlineQuery stubCourseOutlineQuery() {
        return courseId -> Optional.empty();
    }

    @Bean
    CourseMembershipQuery stubCourseMembershipQuery() {
        return (userId, courseId) -> Optional.empty();
    }

    @Bean
    CourseSummaryQuery stubCourseSummaryQuery() {
        return courseIds -> List.of();
    }

    @Bean
    TaughtCourses stubTaughtCourses() {
        return new TaughtCourses() {
            @Override
            public List<UUID> taughtBy(UUID userId) {
                return List.of();
            }

            @Override
            public List<UUID> staffedBy(UUID userId) {
                return List.of();
            }
        };
    }

    @Bean
    LessonContentQuery stubLessonContentQuery() {
        return (courseId, lessonId) -> Optional.empty();
    }

    @Bean
    CourseEnrollmentPolicy stubCourseEnrollmentPolicy() {
        return (courseId, code) -> true;
    }

    @Bean
    CourseAssetUsageQuery stubCourseAssetUsageQuery() {
        return assetId -> Set.of();
    }

    @Bean
    CourseStatistics stubCourseStatistics() {
        return () -> new CourseStatistics.Counts(0, 0);
    }
}
