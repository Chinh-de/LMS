package com.lms.course.application.usecase;

import com.lms.course.application.port.CourseRepository;
import com.lms.course.domain.Course;
import com.lms.shared.kernel.NotFoundException;

import java.util.UUID;

/** Tải khóa học kèm kiểm tra quyền giảng viên, dùng chung cho các use case soạn khóa. */
final class Courses {

    private Courses() {
    }

    static Course load(CourseRepository courses, UUID courseId) {
        return courses.findById(courseId)
                .orElseThrow(() -> new NotFoundException("course_not_found", "Không tìm thấy khóa học"));
    }

    static Course loadForInstructor(CourseRepository courses, UUID courseId, UUID actorId) {
        var course = load(courses, courseId);
        course.requireInstructor(actorId);
        return course;
    }
}
