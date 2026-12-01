package com.lms.course.contracts;

import java.util.UUID;

/** {@code position} là thứ tự trong cả khóa, bắt đầu từ 1. */
public record LessonRef(UUID lessonId, int position, String title, UUID sectionId, String sectionTitle,
                        String type) {
}
