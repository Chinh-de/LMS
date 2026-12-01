package com.lms.course.contracts;

import java.util.UUID;

public record LessonRef(UUID lessonId, int position, String title) {
}
