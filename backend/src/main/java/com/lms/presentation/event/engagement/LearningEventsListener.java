package com.lms.presentation.event.engagement;

import com.lms.application.usecase.engagement.ProjectEnrollment;
import com.lms.application.usecase.engagement.ProjectLessonCompletion;
import com.lms.application.event.learning.LessonCompleted;
import com.lms.application.event.learning.StudentEnrolled;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Observer: module learning không biết engagement tồn tại. {@code id} cố định để event
 * chưa xử lý vẫn tìm được listener sau khi đổi tên class hoặc phương thức.
 */
@Component
class LearningEventsListener {

    private final ProjectEnrollment projectEnrollment;
    private final ProjectLessonCompletion projectCompletion;

    LearningEventsListener(ProjectEnrollment projectEnrollment,
                           ProjectLessonCompletion projectCompletion) {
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
