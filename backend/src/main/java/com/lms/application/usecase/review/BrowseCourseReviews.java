package com.lms.application.usecase.review;

import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;

import java.util.UUID;

/** Khách hoặc học viên xem điểm trung bình và danh sách đánh giá công khai của khóa đã xuất bản. */
public interface BrowseCourseReviews {

    record CourseReviewsPage(double average, long count, PageResult<ReviewCourse.ReviewItem> reviews) {}

    CourseReviewsPage execute(UUID courseId, PageQuery page);
}
