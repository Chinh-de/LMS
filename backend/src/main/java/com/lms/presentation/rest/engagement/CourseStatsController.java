package com.lms.presentation.rest.engagement;

import com.lms.application.usecase.engagement.GetCourseStats;
import com.lms.application.api.identity.CurrentUserProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
class CourseStatsController {

    record StatsResponse(int studentCount, int completedLessonCount) {}

    private final GetCourseStats getStats;
    private final CurrentUserProvider currentUser;

    CourseStatsController(GetCourseStats getStats, CurrentUserProvider currentUser) {
        this.getStats = getStats;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/v1/courses/{courseId}/stats")
    StatsResponse stats(@PathVariable UUID courseId) {
        var stats = getStats.execute(currentUser.require().id(), courseId);
        return new StatsResponse(stats.studentCount(), stats.completedLessonCount());
    }
}
