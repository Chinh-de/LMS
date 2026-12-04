package com.lms.learning.presentation.rest;

import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.learning.application.query.LessonSummaryQuery;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
class LessonSummaryController {

    record SummaryResponse(String text) {}

    private final LessonSummaryQuery summaries;
    private final CurrentUserProvider currentUser;

    LessonSummaryController(LessonSummaryQuery summaries, CurrentUserProvider currentUser) {
        this.summaries = summaries;
        this.currentUser = currentUser;
    }

    @PostMapping("/api/v1/courses/{courseId}/learning/lessons/{lessonId}/summary")
    SummaryResponse summarize(@PathVariable UUID courseId, @PathVariable UUID lessonId) {
        return new SummaryResponse(summaries.summarize(currentUser.require().id(), courseId, lessonId));
    }
}
