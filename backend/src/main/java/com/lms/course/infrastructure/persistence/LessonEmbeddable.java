package com.lms.course.infrastructure.persistence;

import com.lms.course.domain.Lesson;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.UUID;

@Embeddable
record LessonEmbeddable(
        @Column(name = "lesson_id") UUID lessonId,
        @Column(name = "title") String title,
        @Column(name = "position") int position) {

    static LessonEmbeddable from(Lesson lesson) {
        return new LessonEmbeddable(lesson.id(), lesson.title(), lesson.position());
    }

    Lesson toDomain() {
        return new Lesson(lessonId, title, position);
    }
}
