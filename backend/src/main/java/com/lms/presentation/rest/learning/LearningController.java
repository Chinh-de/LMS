package com.lms.presentation.rest.learning;

import com.lms.application.api.course.LessonContentQuery.AttachmentRef;
import com.lms.application.api.course.LessonContentQuery.LessonDetail;
import com.lms.application.api.identity.CurrentUserProvider;
import com.lms.application.query.learning.ListMyEnrollments;
import com.lms.application.query.learning.ViewLearning;
import com.lms.application.usecase.learning.RecordWatch;
import com.lms.kernel.PageQuery;
import com.lms.kernel.PageResult;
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

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class LearningController {

    record SegmentRequest(int from, int to) {}

    record WatchRequest(int durationSeconds, int positionSeconds,
                        @NotNull @Size(max = 200) List<@NotNull SegmentRequest> segments) {}

    record EnrollmentResponse(UUID enrollmentId, UUID courseId, String title, boolean published,
                              int progressPercent, boolean completed, Instant lastActivityAt) {

        static EnrollmentResponse of(ListMyEnrollments.Item i) {
            return new EnrollmentResponse(i.enrollmentId(), i.courseId(), i.title(), i.published(),
                    i.progressPercent(), i.completed(), i.lastActivityAt());
        }
    }

    record LessonStatusResponse(UUID lessonId, int position, String title, UUID sectionId,
                                String sectionTitle, String type, Instant availableFrom, boolean completed,
                                ViewLearning.LockReason lockReason, int watchedPercent, int positionSeconds) {

        static LessonStatusResponse of(ViewLearning.LessonStatus l) {
            return new LessonStatusResponse(l.lessonId(), l.position(), l.title(), l.sectionId(),
                    l.sectionTitle(), l.type(), l.availableFrom(), l.completed(), l.lockReason(),
                    l.watchedPercent(), l.positionSeconds());
        }
    }

    record LearningPageResponse(UUID enrollmentId, UUID courseId, String title, int progressPercent,
                                boolean completed, List<LessonStatusResponse> lessons) {

        static LearningPageResponse of(ViewLearning.Page p) {
            return new LearningPageResponse(p.enrollmentId(), p.courseId(), p.title(), p.progressPercent(),
                    p.completed(), p.lessons().stream().map(LessonStatusResponse::of).toList());
        }
    }

    record LessonResponse(UUID lessonId, String title, String type, Map<String, String> data,
                          List<AttachmentRef> attachments) {

        static LessonResponse of(LessonDetail l) {
            return new LessonResponse(l.lessonId(), l.title(), l.type(), l.data(), l.attachments());
        }
    }

    record WatchResponse(int watchedPercent, int positionSeconds, boolean completed, int progressPercent) {}

    private final ViewLearning learning;
    private final ListMyEnrollments myEnrollments;
    private final RecordWatch recordWatch;
    private final CurrentUserProvider currentUser;

    LearningController(ViewLearning learning, ListMyEnrollments myEnrollments,
                       RecordWatch recordWatch, CurrentUserProvider currentUser) {
        this.learning = learning;
        this.myEnrollments = myEnrollments;
        this.recordWatch = recordWatch;
        this.currentUser = currentUser;
    }

    @GetMapping("/enrollments")
    PageResult<EnrollmentResponse> mine(@RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        var found = myEnrollments.execute(actor(), new PageQuery(page, size));
        return new PageResult<>(found.items().stream().map(EnrollmentResponse::of).toList(),
                found.page(), found.size(), found.total());
    }

    @GetMapping("/courses/{courseId}/learning")
    LearningPageResponse page(@PathVariable UUID courseId) {
        return LearningPageResponse.of(learning.page(actor(), courseId));
    }

    @GetMapping("/courses/{courseId}/learning/lessons/{lessonId}")
    LessonResponse lesson(@PathVariable UUID courseId, @PathVariable UUID lessonId) {
        return LessonResponse.of(learning.lesson(actor(), courseId, lessonId));
    }

    @PutMapping("/enrollments/{enrollmentId}/lessons/{lessonId}/watch")
    WatchResponse watch(@PathVariable UUID enrollmentId, @PathVariable UUID lessonId,
                        @Valid @RequestBody WatchRequest request) {
        var segments = request.segments().stream()
                .map(s -> new RecordWatch.Segment(s.from(), s.to()))
                .toList();
        var result = recordWatch.execute(new RecordWatch.Command(actor(), enrollmentId, lessonId,
                request.durationSeconds(), request.positionSeconds(), segments));
        return new WatchResponse(result.watchedPercent(), result.positionSeconds(),
                result.completed(), result.progressPercent());
    }

    private UUID actor() {
        return currentUser.require().id();
    }
}
