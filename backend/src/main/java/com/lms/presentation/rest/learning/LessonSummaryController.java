package com.lms.presentation.rest.learning;

import com.lms.application.api.identity.CurrentUserProvider;
import com.lms.application.query.learning.SummarizeLesson;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
class LessonSummaryController {

    record SummaryResponse(String text) {}

    private final SummarizeLesson summaries;
    private final CurrentUserProvider currentUser;

    LessonSummaryController(SummarizeLesson summaries, CurrentUserProvider currentUser) {
        this.summaries = summaries;
        this.currentUser = currentUser;
    }

    @PostMapping("/api/v1/courses/{courseId}/learning/lessons/{lessonId}/summary")
    SummaryResponse summarize(@PathVariable UUID courseId, @PathVariable UUID lessonId) {
        return new SummaryResponse(summaries.summarize(currentUser.require().id(), courseId, lessonId));
    }
}
