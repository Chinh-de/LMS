package com.lms.application.usecase.review;

import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.identity.UserDirectory;
import com.lms.application.api.identity.UserPermissions;
import com.lms.application.api.identity.UserSummary;
import com.lms.application.port.review.ReviewStore;
import com.lms.domain.review.CourseReview;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import com.lms.kernel.Permission;
import com.lms.application.shared.UnitOfWork;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class ModerateReviewsUseCase implements ModerateReviews {

    private final ReviewStore store;
    private final UserPermissions permissions;
    private final CourseSummaryQuery courses;
    private final UserDirectory users;
    private final UnitOfWork unitOfWork;

    public ModerateReviewsUseCase(ReviewStore store, UserPermissions permissions,
                                  CourseSummaryQuery courses, UserDirectory users, UnitOfWork unitOfWork) {
        this.store = store;
        this.permissions = permissions;
        this.courses = courses;
        this.users = users;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public PageResult<ModerationItem> list(UUID actorId, PageQuery page) {
        requireModerator(actorId);
        var raw = store.findAll(page);
        var courseTitles = courses.summaries(raw.items().stream().map(CourseReview::courseId).distinct().toList())
                .stream().collect(Collectors.toMap(CourseSummaryQuery.CourseSummary::courseId,
                        CourseSummaryQuery.CourseSummary::title, (a, b) -> a));
        var authorNames = users.findByIds(raw.items().stream().map(CourseReview::userId).distinct().toList())
                .stream().collect(Collectors.toMap(UserSummary::id, UserSummary::displayName, (a, b) -> a));
        var items = raw.items().stream()
                .map(r -> toModerationItem(r, courseTitles, authorNames))
                .toList();
        return new PageResult<>(items, raw.page(), raw.size(), raw.total());
    }

    @Override
    public ModerationItem setHidden(UUID actorId, UUID reviewId, boolean hidden) {
        requireModerator(actorId);
        var saved = unitOfWork.execute(() -> {
            var found = store.findById(reviewId)
                    .orElseThrow(() -> new NotFoundException("review_not_found", "Không tìm thấy đánh giá"));
            return store.save(found.withHidden(hidden));
        });
        var courseTitles = courses.summaries(List.of(saved.courseId())).stream()
                .collect(Collectors.toMap(CourseSummaryQuery.CourseSummary::courseId,
                        CourseSummaryQuery.CourseSummary::title, (a, b) -> a));
        var authorNames = users.findByIds(List.of(saved.userId())).stream()
                .collect(Collectors.toMap(UserSummary::id, UserSummary::displayName, (a, b) -> a));
        return toModerationItem(saved, courseTitles, authorNames);
    }

    private void requireModerator(UUID actorId) {
        if (!permissions.allows(actorId, Permission.REVIEW_MODERATE)) {
            throw new ForbiddenException("forbidden", "Không có quyền kiểm duyệt đánh giá");
        }
    }

    private static ModerationItem toModerationItem(CourseReview r, Map<UUID, String> courseTitles,
                                                   Map<UUID, String> authorNames) {
        return new ModerationItem(r.id(), r.courseId(),
                courseTitles.getOrDefault(r.courseId(), "Khóa học"),
                authorNames.getOrDefault(r.userId(), "Học viên"),
                r.rating(), r.comment(), r.hidden(), r.updatedAt());
    }
}
