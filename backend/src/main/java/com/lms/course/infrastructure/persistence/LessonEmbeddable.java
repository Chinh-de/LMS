package com.lms.course.infrastructure.persistence;

import com.lms.course.domain.Lesson;
import com.lms.course.domain.content.LessonContent;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Embeddable;

import java.util.Map;
import java.util.UUID;

@Embeddable
record LessonEmbeddable(
        @Column(name = "lesson_id") UUID lessonId,
        @Column(name = "section_id") UUID sectionId,
        @Column(name = "title") String title,
        @Column(name = "position") int position,
        @Column(name = "type") String type,
        @Column(name = "content") @Convert(converter = LessonDataConverter.class) Map<String, String> data,
        @Column(name = "deleted") boolean deleted) {

    static LessonEmbeddable from(Lesson lesson) {
        return new LessonEmbeddable(lesson.id(), lesson.sectionId(), lesson.title(), lesson.position(),
                lesson.content().type(), lesson.content().data(), lesson.deleted());
    }

    Lesson toDomain() {
        return new Lesson(lessonId, sectionId, title, position, new LessonContent(type, data), deleted);
    }
}
