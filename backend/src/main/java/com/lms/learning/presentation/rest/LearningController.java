package com.lms.learning.presentation.rest;

import com.lms.course.contracts.LessonContentQuery.LessonDetail;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.learning.application.query.LearningPageQuery;
import com.lms.learning.application.query.MyEnrollmentsQuery;
import com.lms.learning.application.usecase.RecordWatch;
import com.lms.learning.domain.enrollment.WatchedSegments;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class LearningController {

    record SegmentRequest(int from, int to) {}

    record WatchRequest(int durationSeconds, int positionSeconds,
                        @NotNull @Size(max = 200) List<@NotNull SegmentRequest> segments) {}

    private final LearningPageQuery learningPage;
    private final MyEnrollmentsQuery myEnrollments;
    private final RecordWatch recordWatch;
    private final CurrentUserProvider currentUser;

    LearningController(LearningPageQuery learningPage, MyEnrollmentsQuery myEnrollments,
                       RecordWatch recordWatch, CurrentUserProvider currentUser) {
        this.learningPage = learningPage;
        this.myEnrollments = myEnrollments;
        this.recordWatch = recordWatch;
        this.currentUser = currentUser;
    }

    @GetMapping("/enrollments")
    PageResult<MyEnrollmentsQuery.Item> mine(@RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return myEnrollments.execute(actor(), new PageQuery(page, size));
    }

    @GetMapping("/courses/{courseId}/learning")
    LearningPageQuery.Page page(@PathVariable UUID courseId) {
        return learningPage.page(actor(), courseId);
    }

    @GetMapping("/courses/{courseId}/learning/lessons/{lessonId}")
    LessonDetail lesson(@PathVariable UUID courseId, @PathVariable UUID lessonId) {
        return learningPage.lesson(actor(), courseId, lessonId);
    }

    @PutMapping("/enrollments/{enrollmentId}/lessons/{lessonId}/watch")
    RecordWatch.Result watch(@PathVariable UUID enrollmentId, @PathVariable UUID lessonId,
                             @Valid @RequestBody WatchRequest request) {
        var segments = request.segments().stream()
                .map(s -> new WatchedSegments.Segment(s.from(), s.to()))
                .toList();
        return recordWatch.execute(new RecordWatch.Command(actor(), enrollmentId, lessonId,
                request.durationSeconds(), request.positionSeconds(), segments));
    }

    private UUID actor() {
        return currentUser.require().id();
    }
}
