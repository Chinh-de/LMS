package com.lms.review;

import com.lms.application.api.course.CourseSummaryQuery;
import com.lms.application.api.identity.UserDirectory;
import com.lms.application.api.identity.UserPermissions;
import com.lms.application.api.identity.UserSummary;
import com.lms.application.api.learning.CourseParticipants;
import com.lms.application.port.review.ReviewStore;
import com.lms.application.usecase.review.BrowseCourseReviewsUseCase;
import com.lms.application.usecase.review.ModerateReviewsUseCase;
import com.lms.application.usecase.review.ReviewCourse;
import com.lms.application.usecase.review.ReviewCourseUseCase;
import com.lms.domain.review.CourseReview;
import com.lms.domain.review.RatingSummary;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import com.lms.kernel.Permission;
import com.lms.application.shared.UnitOfWork;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReviewUseCasesTest {

    private final UUID publishedCourse = UUID.randomUUID();
    private final UUID draftCourse = UUID.randomUUID();
    private final UUID student = UUID.randomUUID();
    private final UUID outsider = UUID.randomUUID();
    private final UUID moderator = UUID.randomUUID();
    private final FakeReviewStore store = new FakeReviewStore();
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-05T12:00:00Z"), ZoneOffset.UTC);

    private final CourseParticipants participants = new CourseParticipants() {
        @Override public List<UUID> studentIds(UUID courseId) {
            return courseId.equals(publishedCourse) ? List.of(student) : List.of();
        }
        @Override public List<StudentProgress> progress(UUID courseId) { return List.of(); }
        @Override public List<Instant> enrollmentDates(UUID courseId) { return List.of(); }
        @Override public boolean canOpenLesson(UUID u, UUID c, UUID l) { return false; }
    };

    private final CourseSummaryQuery courses = ids -> ids.stream()
            .filter(id -> id.equals(publishedCourse) || id.equals(draftCourse))
            .map(id -> new CourseSummaryQuery.CourseSummary(id, "Khóa học", id.equals(publishedCourse)))
            .toList();

    private final UserDirectory users = new UserDirectory() {
        @Override public Optional<UserSummary> findActiveByEmail(String email) { return Optional.empty(); }
        @Override public List<UserSummary> findByIds(Collection<UUID> ids) {
            return ids.stream().map(id -> new UserSummary(id, "a@lms.test", "Học viên A")).toList();
        }
    };

    private final UserPermissions permissions = (userId, p) ->
            userId.equals(moderator) && p == Permission.REVIEW_MODERATE;

    private final UnitOfWork unitOfWork = new UnitOfWork() {
        @Override public <T> T execute(Supplier<T> work) { return work.get(); }
    };

    private final ReviewCourseUseCase reviewUseCase =
            new ReviewCourseUseCase(store, participants, courses, users, unitOfWork, clock);
    private final BrowseCourseReviewsUseCase browseUseCase =
            new BrowseCourseReviewsUseCase(store, courses);
    private final ModerateReviewsUseCase moderateUseCase =
            new ModerateReviewsUseCase(store, permissions, courses, users, unitOfWork);

    @Test
    void onlyEnrolledStudentCanSubmitReview() {
        assertThatThrownBy(() -> reviewUseCase.submit(outsider, publishedCourse, 5, "Tốt"))
                .isInstanceOf(ForbiddenException.class);

        var created = reviewUseCase.submit(student, publishedCourse, 4, "Khá tốt");
        assertThat(created.rating()).isEqualTo(4);
        assertThat(created.authorName()).isEqualTo("Học viên A");
    }

    @Test
    void resubmittingOverwritesExistingReview() {
        var first = reviewUseCase.submit(student, publishedCourse, 3, "Tạm");
        var second = reviewUseCase.submit(student, publishedCourse, 5, "Tuyệt vời");

        assertThat(second.id()).isEqualTo(first.id());
        assertThat(second.rating()).isEqualTo(5);
        assertThat(store.countAll()).isEqualTo(1);
    }

    @Test
    void authorCanDeleteOwnReview() {
        reviewUseCase.submit(student, publishedCourse, 5, "Hay");
        reviewUseCase.deleteMine(student, publishedCourse);

        assertThatThrownBy(() -> reviewUseCase.mine(student, publishedCourse))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> reviewUseCase.deleteMine(student, publishedCourse))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void moderatorCanHideAndHiddenReviewStaysHiddenWhenRevised() {
        var created = reviewUseCase.submit(student, publishedCourse, 2, "Không hay");

        assertThatThrownBy(() -> moderateUseCase.setHidden(student, created.id(), true))
                .isInstanceOf(ForbiddenException.class);

        var hidden = moderateUseCase.setHidden(moderator, created.id(), true);
        assertThat(hidden.hidden()).isTrue();
        assertThat(browseUseCase.execute(publishedCourse, new PageQuery(0, 10)).count()).isZero();

        reviewUseCase.submit(student, publishedCourse, 5, "Đã sửa");
        assertThat(store.findById(created.id()).orElseThrow().hidden()).isTrue();
    }

    @Test
    void guestCanBrowsePublishedCourseReviewsButUnpublishedReturns404() {
        reviewUseCase.submit(student, publishedCourse, 5, "Rất hay");

        var page = browseUseCase.execute(publishedCourse, new PageQuery(0, 10));
        assertThat(page.average()).isEqualTo(5.0);
        assertThat(page.count()).isEqualTo(1);
        assertThat(page.reviews().items()).hasSize(1);

        assertThatThrownBy(() -> browseUseCase.execute(draftCourse, new PageQuery(0, 10)))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> browseUseCase.execute(UUID.randomUUID(), new PageQuery(0, 10)))
                .isInstanceOf(NotFoundException.class);
    }

    private static final class FakeReviewStore implements ReviewStore {
        private final Map<UUID, CourseReview> data = new HashMap<>();

        @Override public Optional<CourseReview> findByCourseAndUser(UUID courseId, UUID userId) {
            return data.values().stream()
                    .filter(r -> r.courseId().equals(courseId) && r.userId().equals(userId))
                    .findFirst();
        }
        @Override public Optional<CourseReview> findById(UUID id) { return Optional.ofNullable(data.get(id)); }
        @Override public CourseReview save(CourseReview review) {
            data.put(review.id(), review);
            return review;
        }
        @Override public boolean deleteByCourseAndUser(UUID courseId, UUID userId) {
            var found = findByCourseAndUser(courseId, userId);
            found.ifPresent(r -> data.remove(r.id()));
            return found.isPresent();
        }
        @Override public RatingSummary summarizeVisible(UUID courseId) {
            var visible = data.values().stream()
                    .filter(r -> r.courseId().equals(courseId) && !r.hidden())
                    .toList();
            if (visible.isEmpty()) return new RatingSummary(0.0, 0);
            var avg = visible.stream().mapToInt(CourseReview::rating).average().orElse(0.0);
            return RatingSummary.of(avg, visible.size());
        }
        @Override public PageResult<ReviewCourse.ReviewItem> findVisibleByCourse(UUID courseId, PageQuery page) {
            var visible = data.values().stream()
                    .filter(r -> r.courseId().equals(courseId) && !r.hidden())
                    .map(r -> new ReviewCourse.ReviewItem(r.id(), r.courseId(), "Học viên A",
                            r.rating(), r.comment(), r.updatedAt()))
                    .toList();
            return new PageResult<>(visible, page.page(), page.size(), visible.size());
        }
        @Override public PageResult<CourseReview> findAll(PageQuery page) {
            var all = List.copyOf(data.values());
            return new PageResult<>(all, page.page(), page.size(), all.size());
        }
        int countAll() { return data.size(); }
    }
}
