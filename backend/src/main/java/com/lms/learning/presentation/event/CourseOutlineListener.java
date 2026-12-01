package com.lms.learning.presentation.event;

import com.lms.course.contracts.CourseOutlineChanged;
import com.lms.learning.application.usecase.RefreshCompletionsUseCase;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class CourseOutlineListener {

    private final RefreshCompletionsUseCase refreshCompletions;

    CourseOutlineListener(RefreshCompletionsUseCase refreshCompletions) {
        this.refreshCompletions = refreshCompletions;
    }

    @ApplicationModuleListener(id = "learning.on-course-outline-changed")
    void on(CourseOutlineChanged event) {
        refreshCompletions.execute(event.eventId(), event.courseId());
    }
}
