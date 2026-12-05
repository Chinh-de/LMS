package com.lms.application.port.review;

import com.lms.application.usecase.review.ReviewCourse;
import com.lms.domain.review.CourseReview;
import com.lms.domain.review.RatingSummary;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.util.Optional;
import java.util.UUID;

public interface ReviewStore {

    Optional<CourseReview> findByCourseAndUser(UUID courseId, UUID userId);

    Optional<CourseReview> findById(UUID id);

    CourseReview save(CourseReview review);

    boolean deleteByCourseAndUser(UUID courseId, UUID userId);

    RatingSummary summarizeVisible(UUID courseId);

    PageResult<ReviewCourse.ReviewItem> findVisibleByCourse(UUID courseId, PageQuery page);

    PageResult<CourseReview> findAll(PageQuery page);
}
