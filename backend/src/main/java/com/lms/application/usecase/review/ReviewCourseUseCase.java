package com.lms.application.usecase.review;

import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.identity.UserDirectory;
import com.lms.application.api.learning.CourseParticipants;
import com.lms.application.port.review.ReviewStore;
import com.lms.domain.review.CourseReview;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;
import com.lms.application.shared.UnitOfWork;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class ReviewCourseUseCase implements ReviewCourse {

    private final ReviewStore store;
    private final CourseParticipants participants;
    private final CourseSummaryQuery courses;
    private final UserDirectory users;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public ReviewCourseUseCase(ReviewStore store, CourseParticipants participants,
                               CourseSummaryQuery courses, UserDirectory users,
                               UnitOfWork unitOfWork, Clock clock) {
        this.store = store;
        this.participants = participants;
        this.courses = courses;
        this.users = users;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public ReviewItem submit(UUID actorId, UUID courseId, int rating, String comment) {
        requirePublishedCourse(courseId);
        if (!participants.studentIds(courseId).contains(actorId)) {
            throw new ForbiddenException("not_enrolled", "Chỉ học viên đang học khóa mới được đánh giá");
        }
        var now = clock.instant();
        var saved = unitOfWork.execute(() -> {
            var review = store.findByCourseAndUser(courseId, actorId)
                    .map(existing -> existing.revise(rating, comment, now))
                    .orElseGet(() -> CourseReview.submit(courseId, actorId, rating, comment, now));
            return store.save(review);
        });
        return toItem(saved, authorName(actorId));
    }

    @Override
    public ReviewItem mine(UUID actorId, UUID courseId) {
        var found = store.findByCourseAndUser(courseId, actorId)
                .orElseThrow(() -> new NotFoundException("review_not_found", "Bạn chưa đánh giá khóa này"));
        return toItem(found, authorName(actorId));
    }

    @Override
    public void deleteMine(UUID actorId, UUID courseId) {
        var deleted = unitOfWork.execute(() -> store.deleteByCourseAndUser(courseId, actorId));
        if (!deleted) {
            throw new NotFoundException("review_not_found", "Bạn chưa đánh giá khóa này");
        }
    }

    private void requirePublishedCourse(UUID courseId) {
        var published = courses.summaries(List.of(courseId)).stream()
                .anyMatch(CourseSummaryQuery.CourseSummary::published);
        if (!published) {
            throw new NotFoundException("course_not_found", "Không tìm thấy khóa học");
        }
    }

    private String authorName(UUID userId) {
        return users.findByIds(List.of(userId)).stream()
                .findFirst()
                .map(u -> u.displayName())
                .orElse("Học viên");
    }

    private static ReviewItem toItem(CourseReview review, String authorName) {
        return new ReviewItem(review.id(), review.courseId(), authorName,
                review.rating(), review.comment(), review.updatedAt());
    }
}
