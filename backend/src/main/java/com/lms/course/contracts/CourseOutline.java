package com.lms.course.contracts;

import java.util.List;
import java.util.UUID;

public record CourseOutline(UUID courseId, List<LessonRef> lessons) {
}
