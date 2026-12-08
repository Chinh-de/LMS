package com.lms.application.usecase.review;

import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.port.review.ReviewStore;
import com.lms.kernel.NotFoundException;
import com.lms.kernel.PageQuery;

import java.util.List;
import java.util.UUID;

public class BrowseCourseReviewsUseCase implements BrowseCourseReviews {

    private final ReviewStore store;
    private final CourseSummaryQuery courses;

    public BrowseCourseReviewsUseCase(ReviewStore store, CourseSummaryQuery courses) {
        this.store = store;
        this.courses = courses;
    }

    @Override
    public CourseReviewsPage execute(UUID courseId, PageQuery page) {
        var published = courses.summaries(List.of(courseId)).stream()
                .anyMatch(CourseSummaryQuery.CourseSummary::published);
        if (!published) {
            throw new NotFoundException("course_not_found", "Không tìm thấy khóa học");
        }
        var summary = store.summarizeVisible(courseId);
        var reviews = store.findVisibleByCourse(courseId, page);
        return new CourseReviewsPage(summary.average(), summary.count(), reviews);
    }
}
