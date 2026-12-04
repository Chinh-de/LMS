package com.lms.application.usecase.learning;

import com.lms.application.api.course.CourseOutline;
import com.lms.application.api.course.LessonRef;
import com.lms.domain.learning.enrollment.Enrollment;
import com.lms.domain.learning.enrollment.LessonStep;
import com.lms.kernel.ForbiddenException;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Đổi outline của module course thành lộ trình mà domain hiểu. */
public final class CoursePath {

    private CoursePath() {
    }

    public static List<LessonStep> steps(CourseOutline outline) {
        return outline.lessons().stream()
                .map(l -> new LessonStep(l.lessonId(), l.availableFrom()))
                .toList();
    }

    public static Set<UUID> lessonIds(CourseOutline outline) {
        return outline.lessons().stream().map(LessonRef::lessonId).collect(Collectors.toSet());
    }

    public static void requireOpen(Enrollment enrollment, CourseOutline outline, UUID lessonId, Instant now) {
        if (enrollment.lockOf(lessonId, steps(outline), now).isPresent()) {
            throw new ForbiddenException("lesson_locked", "Bài học đang khóa");
        }
    }
}
