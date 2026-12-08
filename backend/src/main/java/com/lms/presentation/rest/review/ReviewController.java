package com.lms.presentation.rest.review;

import com.lms.application.api.identity.CurrentUserProvider;
import com.lms.application.usecase.review.BrowseCourseReviews;
import com.lms.application.usecase.review.ModerateReviews;
import com.lms.application.usecase.review.ReviewCourse;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class ReviewController {

    record SubmitReviewRequest(@NotNull Integer rating, String comment) {}

    record HiddenRequest(@NotNull Boolean hidden) {}

    private final ReviewCourse reviewCourse;
    private final BrowseCourseReviews browseReviews;
    private final ModerateReviews moderateReviews;
    private final CurrentUserProvider currentUser;

    ReviewController(ReviewCourse reviewCourse, BrowseCourseReviews browseReviews,
                     ModerateReviews moderateReviews, CurrentUserProvider currentUser) {
        this.reviewCourse = reviewCourse;
        this.browseReviews = browseReviews;
        this.moderateReviews = moderateReviews;
        this.currentUser = currentUser;
    }

    @GetMapping("/courses/{courseId}/reviews")
    BrowseCourseReviews.CourseReviewsPage listPublic(@PathVariable UUID courseId,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return browseReviews.execute(courseId, new PageQuery(page, size));
    }

    @GetMapping("/courses/{courseId}/reviews/mine")
    ReviewCourse.ReviewItem mine(@PathVariable UUID courseId) {
        return reviewCourse.mine(currentUser.require().id(), courseId);
    }

    @PutMapping("/courses/{courseId}/reviews/mine")
    ReviewCourse.ReviewItem submit(@PathVariable UUID courseId, @Valid @RequestBody SubmitReviewRequest request) {
        return reviewCourse.submit(currentUser.require().id(), courseId, request.rating(), request.comment());
    }

    @DeleteMapping("/courses/{courseId}/reviews/mine")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteMine(@PathVariable UUID courseId) {
        reviewCourse.deleteMine(currentUser.require().id(), courseId);
    }

    @GetMapping("/reviews")
    PageResult<ModerateReviews.ModerationItem> listAll(@RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "20") int size) {
        return moderateReviews.list(currentUser.require().id(), new PageQuery(page, size));
    }

    @PutMapping("/reviews/{id}/hidden")
    ModerateReviews.ModerationItem setHidden(@PathVariable UUID id, @Valid @RequestBody HiddenRequest request) {
        return moderateReviews.setHidden(currentUser.require().id(), id, request.hidden());
    }
}
