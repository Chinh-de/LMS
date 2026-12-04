package com.lms.application.usecase.course;

import com.lms.application.event.course.LessonAdded;
import com.lms.application.event.course.CourseOutlineChanged;
import com.lms.application.shared.EventPublisher;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

/** Công bố thay đổi outline. Phải gọi trong cùng transaction với thay đổi. */
public class OutlineChanges {

    private final EventPublisher publisher;
    private final Clock clock;

    public OutlineChanges(EventPublisher publisher, Clock clock) {
        this.publisher = publisher;
        this.clock = clock;
    }

    void announce(UUID courseId) {
        publisher.publish(List.of(new CourseOutlineChanged(UUID.randomUUID(), clock.instant(), courseId)));
    }

    void lessonAdded(UUID courseId, UUID lessonId, String title) {
        publisher.publish(List.of(
                new LessonAdded(UUID.randomUUID(), clock.instant(), courseId, lessonId, title)));
    }
}
