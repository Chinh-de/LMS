package com.lms.application.usecase.course;

import com.lms.application.port.course.CourseRepository;
import com.lms.domain.course.Course;
import com.lms.kernel.NotFoundException;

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
