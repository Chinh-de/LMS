package com.lms.engagement.presentation.event;

import com.lms.engagement.application.usecase.ProjectEnrollmentUseCase;
import com.lms.engagement.application.usecase.ProjectLessonCompletionUseCase;
import com.lms.learning.contracts.LessonCompleted;
import com.lms.learning.contracts.StudentEnrolled;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Observer: module learning không biết engagement tồn tại. {@code id} cố định để event
 * chưa xử lý vẫn tìm được listener sau khi đổi tên class hoặc phương thức.
 */
@Component
class LearningEventsListener {

    private final ProjectEnrollmentUseCase projectEnrollment;
    private final ProjectLessonCompletionUseCase projectCompletion;

    LearningEventsListener(ProjectEnrollmentUseCase projectEnrollment,
                           ProjectLessonCompletionUseCase projectCompletion) {
        this.projectEnrollment = projectEnrollment;
        this.projectCompletion = projectCompletion;
    }

    @ApplicationModuleListener(id = "engagement.on-student-enrolled")
    void on(StudentEnrolled event) {
        projectEnrollment.execute(event.eventId(), event.courseId());
    }

    @ApplicationModuleListener(id = "engagement.on-lesson-completed")
    void on(LessonCompleted event) {
        projectCompletion.execute(event.eventId(), event.courseId());
    }
}
